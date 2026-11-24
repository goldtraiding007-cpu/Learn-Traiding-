package com.tradingacademy.api.security;

import com.tradingacademy.api.user.enums.AccountStatus;
import com.tradingacademy.api.user.repository.UserAccountRepository;
import jakarta.servlet.*;
import jakarta.servlet.http.*;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

public class AccountSessionFilter extends OncePerRequestFilter {

    private final UserAccountRepository users;

    public AccountSessionFilter(UserAccountRepository users) {
        this.users = users;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain chain
    ) throws ServletException, IOException {

        Authentication authentication = SecurityContextHolder
                .getContext().getAuthentication();

        if (authentication != null
                && authentication.isAuthenticated()
                && !(authentication instanceof AnonymousAuthenticationToken)) {

            boolean valid = false;

            if (authentication.getPrincipal()
                    instanceof AccountPrincipal principal) {

                valid = users.findByEmailIgnoreCase(authentication.getName())
                        .filter(user ->
                                user.getStatus() == AccountStatus.ACTIVE
                        )
                        .filter(user ->
                                user.getCredentialsVersion()
                                        == principal.getCredentialsVersion()
                        )
                        .filter(user ->
                                authentication.getAuthorities().stream()
                                        .anyMatch(authority ->
                                                authority.getAuthority().equals(
                                                        "ROLE_" + user.getRole().name()
                                                )
                                        )
                        )
                        .isPresent();
            }

            if (!valid) {
                HttpSession session = request.getSession(false);

                if (session != null) {
                    session.invalidate();
                }

                SecurityContextHolder.clearContext();

                response.setStatus(401);
                response.setContentType("application/json");
                response.setCharacterEncoding("UTF-8");
                response.getWriter().write(
                        "{\"message\":\"Session invalide. Reconnectez-vous.\"}"
                );

                return;
            }
        }

        chain.doFilter(request, response);
    }
}