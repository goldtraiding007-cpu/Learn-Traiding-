package com.tradingacademy.api.security;

import com.tradingacademy.api.user.repository.UserAccountRepository;
import org.springframework.security.core.userdetails.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;

@Service
public class CustomUserDetailsService implements UserDetailsService {

    private final UserAccountRepository users;

    public CustomUserDetailsService(UserAccountRepository users) {
        this.users = users;
    }

    @Override
    @Transactional(readOnly = true)
    public UserDetails loadUserByUsername(String username) {
        return users.findByEmailIgnoreCase(
                        username.strip().toLowerCase(Locale.ROOT)
                )
                .map(AccountPrincipal::new)
                .orElseThrow(() ->
                        new UsernameNotFoundException(
                                "Identifiants invalides."
                        )
                );
    }
}