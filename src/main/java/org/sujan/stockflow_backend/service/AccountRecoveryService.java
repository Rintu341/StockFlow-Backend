package org.sujan.stockflow_backend.service;

import org.springframework.stereotype.Service;
import org.sujan.stockflow_backend.entity.AccountStatus;
import org.sujan.stockflow_backend.entity.TokenPurpose;
import org.sujan.stockflow_backend.exception.InvalidCodeException;
import org.sujan.stockflow_backend.mail.EmailService;
import org.sujan.stockflow_backend.mail.EmailTemplates;
import org.sujan.stockflow_backend.repository.UserRepository;
import org.sujan.stockflow_backend.security.RateLimiter;

import java.time.Duration;

/**
 * Public "forgot password" and "set password" logic.
 * Deliberately NOT @Transactional: the code is saved and committed first (inside
 * AccountTokenService), and only then is the email sent, so we never email a code
 * that was not actually stored.
 */
@Service
public class AccountRecoveryService {

    private static final Duration HOUR = Duration.ofHours(1);

    private final UserRepository users;
    private final AccountTokenService tokenService;
    private final EmailService emailService;
    private final RateLimiter rateLimiter;

    public AccountRecoveryService(UserRepository users,
                                  AccountTokenService tokenService,
                                  EmailService emailService,
                                  RateLimiter rateLimiter) {
        this.users = users;
        this.tokenService = tokenService;
        this.emailService = emailService;
        this.rateLimiter = rateLimiter;
    }

    /**
     * Always ends the same way for the caller, whether the email exists or not,
     * so this endpoint cannot be used to find out who has an account.
     */
    public void forgotPassword(String rawEmail, String clientIp) {
        rateLimiter.requireAllowed("forgot:ip:" + clientIp, 10, HOUR);

        String email = rawEmail.trim();
        // Per-email limit is SILENT: a visible error here would tell an attacker the email is real
        if (!rateLimiter.tryAcquire("forgot:email:" + email.toLowerCase(), 3, HOUR)) {
            return;
        }

        users.findByEmail(email).ifPresent(user -> {
            boolean setUp = user.getStatus() == AccountStatus.ACTIVE && !user.isMustChangePassword();
            if (!setUp) {
                // Not set up yet: no reset code, only a pointer to the invitation
                emailService.send(EmailTemplates.accountNotSetUp(user.getEmail(), user.getUsername()));
                return;
            }
            AccountTokenService.IssuedCode issued = tokenService.issue(user, TokenPurpose.RESET);
            emailService.send(EmailTemplates.resetCode(
                    user.getEmail(), user.getUsername(), issued.code(),
                    (int) issued.validFor().toMinutes()));
        });
    }

    public void setPassword(String email, String code, String newPassword, String clientIp) {
        rateLimiter.requireAllowed("setpw:ip:" + clientIp, 30, HOUR);

        if (tokenService.completeSetup(email, code, newPassword)
                != AccountTokenService.SetupOutcome.SUCCESS) {
            throw new InvalidCodeException();
        }
    }
}
