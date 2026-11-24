package com.tradingacademy.api.passwordreset.repository;

import com.tradingacademy.api.passwordreset.entity.PasswordResetToken;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

public interface PasswordResetTokenRepository
        extends JpaRepository<PasswordResetToken, UUID> {

    @Query("""
            SELECT token.user.id
            FROM PasswordResetToken token
            WHERE token.tokenHash = :hash
            """)
    Optional<UUID> findUserIdByTokenHash(
            @Param("hash") String hash
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT token
            FROM PasswordResetToken token
            WHERE token.tokenHash = :hash
            """)
    Optional<PasswordResetToken> findByHashForUpdate(
            @Param("hash") String hash
    );

    @Modifying(flushAutomatically = true)
    @Query("""
            UPDATE PasswordResetToken token
            SET token.revokedAt = :now
            WHERE token.user.id = :userId
              AND token.usedAt IS NULL
              AND token.revokedAt IS NULL
            """)
    int revokeUnused(
            @Param("userId") UUID userId,
            @Param("now") Instant now
    );
}