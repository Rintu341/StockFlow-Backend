package org.sujan.stockflow_backend.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.HexFormat;
import java.util.Locale;

/**
 * Makes, normalises and checks one-time codes.
 *
 * Codes are hashed with HMAC-SHA256 using a secret key (the "pepper") that lives in an
 * environment variable, not in the database. Short codes can be brute-forced from a plain
 * hash in milliseconds; with the secret key, a stolen database alone is not enough.
 */
@Component
public class AccountCodes {

    // 32 characters: no I and O (look like 1 and 0), no 0 and 1
    private static final String ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final int INVITE_LENGTH = 8;

    private final SecureRandom random = new SecureRandom();
    private final SecretKeySpec key;

    public AccountCodes(@Value("${app.security.token-pepper}") String pepper) {
        if (pepper == null || pepper.length() < 32) {
            throw new IllegalStateException(
                    "app.security.token-pepper (TOKEN_PEPPER) must be at least 32 characters");
        }
        this.key = new SecretKeySpec(pepper.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
    }

    /** 8 characters, about 40 bits. Used for invitations (longer life, so longer code). */
    public String newInviteCode() {
        StringBuilder sb = new StringBuilder(INVITE_LENGTH);
        for (int i = 0; i < INVITE_LENGTH; i++) {
            sb.append(ALPHABET.charAt(random.nextInt(ALPHABET.length())));
        }
        return sb.toString();
    }

    /** 6 digits. Safe only because of the attempt limit and the short life. */
    public String newResetCode() {
        return String.format("%06d", random.nextInt(1_000_000));
    }

    /** People type codes with spaces, dashes and lower case. */
    public String normalize(String raw) {
        return raw.replaceAll("[\\s-]", "").toUpperCase(Locale.ROOT);
    }

    // The user id is part of the input, so the same code for two users gives two different hashes
    public String hash(Long userId, String normalizedCode) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");     // Mac is not thread-safe: one per call
            mac.init(key);
            byte[] out = mac.doFinal((userId + ":" + normalizedCode).getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(out);
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("HMAC is not available", e);
        }
    }

    // Constant-time comparison, so response time does not leak how many characters matched
    public boolean matches(String storedHash, Long userId, String enteredRaw) {
        String candidate = hash(userId, normalize(enteredRaw));
        return MessageDigest.isEqual(
                candidate.getBytes(StandardCharsets.UTF_8),
                storedHash.getBytes(StandardCharsets.UTF_8));
    }
}
