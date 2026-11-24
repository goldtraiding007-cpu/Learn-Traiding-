package com.tradingacademy.api.auth.controller;

import com.tradingacademy.api.auth.dto.AuthenticatedUserResponse;
import com.tradingacademy.api.auth.dto.LoginRequest;
import com.tradingacademy.api.auth.service.AuthService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.session.SessionAuthenticationStrategy;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.*;
import com.tradingacademy.api.security.AccountPrincipal;

import java.util.Locale;
import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthenticationManager authenticationManager;
    private final AuthService authService;
    private final SecurityContextRepository securityContextRepository;
    private final SessionAuthenticationStrategy sessionAuthenticationStrategy;

    public AuthController(
            AuthenticationManager authenticationManager,
            AuthService authService,
            SecurityContextRepository securityContextRepository,
            SessionAuthenticationStrategy sessionAuthenticationStrategy
    ) {
        this.authenticationManager = authenticationManager;
        this.authService = authService;
        this.securityContextRepository = securityContextRepository;
        this.sessionAuthenticationStrategy = sessionAuthenticationStrategy;
    }

    @GetMapping("/csrf")
    public Map<String, String> csrf(CsrfToken csrfToken) {
        return Map.of(
                "headerName", csrfToken.getHeaderName(),
                "token", csrfToken.getToken()
        );
    }

    @PostMapping("/login")
    public AuthenticatedUserResponse login(
            @Valid @RequestBody LoginRequest loginRequest,
            HttpServletRequest request,
            HttpServletResponse response
    ) {
        String email = loginRequest.email()
                .strip()
                .toLowerCase(Locale.ROOT);

        // Vérifie le compte et son mot de passe.
        Authentication authentication = authenticationManager.authenticate(
                UsernamePasswordAuthenticationToken.unauthenticated(
                        email,
                        loginRequest.password()
                )
        );

        // Exécuté uniquement après une authentification réussie.
        AccountPrincipal principal =
                (AccountPrincipal) authentication.getPrincipal();

        AuthenticatedUserResponse user =
                authService.recordSuccessfulLogin(
                        authentication.getName(),
                        principal.getCredentialsVersion()
                );

        // Change l'identifiant d'une session existante
        // et invalide l'ancien jeton CSRF.
        sessionAuthenticationStrategy.onAuthentication(
                authentication,
                request,
                response
        );

        SecurityContext context =
                SecurityContextHolder.createEmptyContext();

        context.setAuthentication(authentication);

        SecurityContextHolder.setContext(context);

        // Rend l'authentification disponible aux requêtes suivantes.
        securityContextRepository.saveContext(
                context,
                request,
                response
        );

        return user;
    }

    @GetMapping("/me")
    public AuthenticatedUserResponse me(
            Authentication authentication
    ) {
        return authService.getCurrentUser(
                authentication.getName()
        );
    }
}