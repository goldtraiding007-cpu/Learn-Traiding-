package com.tradingacademy.api.security;

import com.tradingacademy.api.user.entity.UserAccount;
import com.tradingacademy.api.user.enums.AccountStatus;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.User;

import java.util.List;

public class AccountPrincipal extends User {

    private static final long serialVersionUID = 1L;

    private final long credentialsVersion;

    public AccountPrincipal(UserAccount account) {
        super(
                account.getEmail(),

                account.getPasswordHash() != null
                        ? account.getPasswordHash()
                        : "",

                account.getStatus() == AccountStatus.ACTIVE
                        && account.getPasswordHash() != null
                        && !account.getPasswordHash().isBlank(),

                true,
                true,
                true,

                List.of(
                        new SimpleGrantedAuthority(
                                "ROLE_" + account.getRole().name()
                        )
                )
        );

        this.credentialsVersion = account.getCredentialsVersion();
    }

    public long getCredentialsVersion() {
        return credentialsVersion;
    }
}