package org.sujan.stockflow_backend.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;   // Spring's, NOT jakarta.transaction
import org.sujan.stockflow_backend.entity.AccountStatus;
import org.sujan.stockflow_backend.entity.AccountToken;
import org.sujan.stockflow_backend.entity.TokenPurpose;
import org.sujan.stockflow_backend.entity.User;
import org.sujan.stockflow_backend.repository.AccountTokenRepository;
import org.sujan.stockflow_backend.repository.UserRepository;
import org.sujan.stockflow_backend.security.AccountCodes;

import java.time.Duration;
import java.time.Instant;
import java.util.Optional;

/**
 * The only place that creates and redeems one-time codes.
 * It never throws for a bad code: it RETURNS the outcome. Throwing inside a transaction
 * would roll it back and undo the "wrong attempt" counter, letting an attacker guess forever.
 */
@Service
public class AccountTokenService {

    public enum SetupOutcome { SUCCESS, INVALID_CODE }

    public record IssuedCode(String code, Instant expiresAt, Duration validFor) {
    }

    private final AccountTokenRepository tokens;
    private final UserRepository users;
    private final PasswordEncoder passwordEncoder;
    private final AccountCodes codes;
    private final long inviteHours;
    private final long resetMinutes;
    private final int maxAttempts;

    public AccountTokenService(AccountTokenRepository tokens,
                               UserRepository users,
                               PasswordEncoder passwordEncoder,
                               AccountCodes codes,
                               @Value("${app.account.invite-code-hours:72}") long inviteHours,
                               @Value("${app.account.reset-code-minutes:15}") long resetMinutes,
                               @Value("${app.account.max-code-attempts:5}") int maxAttempts) {
        this.tokens = tokens;
        this.users = users;
        this.passwordEncoder = passwordEncoder;
        this.codes = codes;
        this.inviteHours = inviteHours;
        this.resetMinutes = resetMinutes;
        this.maxAttempts = maxAttempts;
    }

    /** Creates a new code for the user and replaces any older unused one. Returns the raw code ONCE. */
    @Transactional
    public IssuedCode issue(User user, TokenPurpose purpose) {
        Instant now = Instant.now();
        tokens.revokeActiveForUser(user.getId(), now);

        String code = purpose == TokenPurpose.INVITE ? codes.newInviteCode() : codes.newResetCode();
        Duration validFor = purpose == TokenPurpose.INVITE
                ? Duration.ofHours(inviteHours)
                : Duration.ofMinutes(resetMinutes);

        AccountToken token = new AccountToken(
                user.getId(), purpose,
                codes.hash(user.getId(), codes.normalize(code)),
                now, now.plus(validFor));
        tokens.save(token);

        return new IssuedCode(code, token.getExpiresAt(), validFor);
    }

    /** Invalidates the user's unused codes without issuing a new one (cancel an invitation). */
    @Transactional
    public void revokeAll(Long userId) {
        tokens.revokeActiveForUser(userId, Instant.now());
    }

    /**
     * Checks the code and, if it is right, sets the password and activates the account,
     * all in one transaction. A wrong code only adds to the attempt counter.
     */
    @Transactional
    public SetupOutcome completeSetup(String email, String enteredCode, String newPassword) {
        Instant now = Instant.now();

        Optional<User> found = users.findByEmail(email.trim());
        if (found.isEmpty()) {
            codes.hash(0L, "DUMMY");          // do similar work, so timing does not reveal unknown emails
            return SetupOutcome.INVALID_CODE;
        }
        User user = found.get();

        AccountToken token = tokens
                .findFirstByUserIdAndConsumedAtIsNullAndRevokedAtIsNullOrderByCreatedAtDesc(user.getId())
                .orElse(null);
        if (token == null || !token.isUsableAt(now, maxAttempts)) {
            return SetupOutcome.INVALID_CODE;
        }

        if (!codes.matches(token.getCodeHash(), user.getId(), enteredCode)) {
            tokens.incrementFailedAttempts(token.getId());
            return SetupOutcome.INVALID_CODE;
        }

        // Two requests with the right code at the same instant: only one gets 1 here
        if (tokens.markConsumed(token.getId(), now) != 1) {
            return SetupOutcome.INVALID_CODE;
        }

        user.setPassword(passwordEncoder.encode(newPassword));   // slow hash, only after the code is right
        user.setStatus(AccountStatus.ACTIVE);
        user.setMustChangePassword(false);
        users.save(user);
        return SetupOutcome.SUCCESS;
    }
}
