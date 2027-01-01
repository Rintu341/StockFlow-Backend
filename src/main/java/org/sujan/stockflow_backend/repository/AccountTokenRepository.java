package org.sujan.stockflow_backend.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.sujan.stockflow_backend.entity.AccountToken;

import java.time.Instant;
import java.util.Optional;

public interface AccountTokenRepository extends JpaRepository<AccountToken, Long> {

    // The newest code that has not been used or replaced (the service checks expiry and attempts)
    Optional<AccountToken> findFirstByUserIdAndConsumedAtIsNullAndRevokedAtIsNullOrderByCreatedAtDesc(Long userId);

    // "Replaced": issuing a new code kills every older unused one
    @Modifying
    @Query("""
            update AccountToken t set t.revokedAt = :now
            where t.userId = :userId and t.consumedAt is null and t.revokedAt is null
            """)
    int revokeActiveForUser(@Param("userId") Long userId, @Param("now") Instant now);

    // Atomic "use it exactly once": returns 1 for the one request that wins, 0 for any other
    @Modifying
    @Query("""
            update AccountToken t set t.consumedAt = :now
            where t.id = :id and t.consumedAt is null and t.revokedAt is null
            """)
    int markConsumed(@Param("id") Long id, @Param("now") Instant now);

    @Modifying
    @Query("update AccountToken t set t.failedAttempts = t.failedAttempts + 1 where t.id = :id")
    int incrementFailedAttempts(@Param("id") Long id);

    @Modifying
    @Query("delete from AccountToken t where t.userId = :userId")
    int deleteByUserId(@Param("userId") Long userId);
}
