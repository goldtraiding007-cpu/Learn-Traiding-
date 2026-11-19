package com.tradingacademy.api.security;

import com.tradingacademy.api.user.entity.UserAccount;
import com.tradingacademy.api.user.enums.AccountStatus;
import com.tradingacademy.api.user.repository.UserAccountRepository;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;

@Service
public class CustomUserDetailsService implements UserDetailsService {

    private final UserAccountRepository userAccountRepository;

    public CustomUserDetailsService(
            UserAccountRepository userAccountRepository
    ) {
        this.userAccountRepository = userAccountRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public UserDetails loadUserByUsername(String username) {
        String email = username.strip().toLowerCase(Locale.ROOT);

        UserAccount account = userAccountRepository
                .findByEmailIgnoreCase(email)
                .orElseThrow(() ->
                        new UsernameNotFoundException(
                                "Identifiants invalides."
                        )
                );

        boolean canLogin =
                account.getStatus() == AccountStatus.ACTIVE
                        && account.getPasswordHash() != null
                        && !account.getPasswordHash().isBlank();

        return User.withUsername(account.getEmail())
                .password(
                        account.getPasswordHash() != null
                                ? account.getPasswordHash()
                                : ""
                )
                .roles(account.getRole().name())
                .disabled(!canLogin)
                .build();
    }
}