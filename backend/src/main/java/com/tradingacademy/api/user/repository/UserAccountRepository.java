package com.tradingacademy.api.user.repository;

import com.tradingacademy.api.user.entity.UserAccount;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import com.tradingacademy.api.user.enums.AccountStatus;
import com.tradingacademy.api.user.enums.Role;

import java.util.List;

import java.util.Optional;
import java.util.UUID;

public interface UserAccountRepository
        extends JpaRepository<UserAccount, UUID> {

    boolean existsByEmailIgnoreCase(String email);

    Optional<UserAccount> findByEmailIgnoreCase(String email);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT account
            FROM UserAccount account
            WHERE account.id = :id
            """)
    Optional<UserAccount> findByIdForUpdate(
            @Param("id") UUID id
    );

    List<UserAccount> findByRoleAndStatusOrderByLastNameAscFirstNameAsc(
            Role role,
            AccountStatus status
    );
}