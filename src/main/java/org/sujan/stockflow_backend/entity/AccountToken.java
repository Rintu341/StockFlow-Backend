package org.sujan.stockflow_backend.entity;

import jakarta.persistence.*;

import java.time.Instant;

/**
 * One one-time code. The code itself is never stored, only a keyed hash of it.
 *
 * Life of a row: Issued -> Used (consumedAt) | Expired (expiresAt passed)
 *                        | Locked (failedAttempts reached the limit)
 *                        | Replaced (revokedAt, a newer code was issued)
 * Only an "Issued" row can be used.
 */
@Entity
@Table(name = "account_tokens", indexes = {
        @Index(name = "idx_account_tokens_user", columnList = "user_id, created_at")
})
public class AccountToken {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private TokenPurpose purpose;

    @Column(nullable = false, length = 64)
    private String codeHash;

    @Column(nullable = false)
    private Instant createdAt;

    @Column(nullable = false)
    private Instant expiresAt;

    private Instant consumedAt;
    private Instant revokedAt;

    @Column(nullable = false)
    private int failedAttempts;

    public AccountToken() {
    }

    public AccountToken(Long userId, TokenPurpose purpose, String codeHash,
                        Instant createdAt, Instant expiresAt) {
        this.userId = userId;
        this.purpose = purpose;
        this.codeHash = codeHash;
        this.createdAt = createdAt;
        this.expiresAt = expiresAt;
    }

    public boolean isUsableAt(Instant now, int maxAttempts) {
        return consumedAt == null
                && revokedAt == null
                && expiresAt.isAfter(now)
                && failedAttempts < maxAttempts;
    }

    public Long getId() { return id; }
    public Long getUserId() { return userId; }
    public TokenPurpose getPurpose() { return purpose; }
    public String getCodeHash() { return codeHash; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getExpiresAt() { return expiresAt; }
    public Instant getConsumedAt() { return consumedAt; }
    public Instant getRevokedAt() { return revokedAt; }
    public int getFailedAttempts() { return failedAttempts; }
}
