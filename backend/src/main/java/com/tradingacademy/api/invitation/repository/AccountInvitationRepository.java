package com.tradingacademy.api.invitation.repository;

import com.tradingacademy.api.invitation.entity.AccountInvitation;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface AccountInvitationRepository
        extends JpaRepository<AccountInvitation, UUID> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT invitation
            FROM AccountInvitation invitation
            WHERE invitation.tokenHash = :tokenHash
            """)
    Optional<AccountInvitation> findByTokenHashForUpdate(
            @Param("tokenHash") String tokenHash
    );
}