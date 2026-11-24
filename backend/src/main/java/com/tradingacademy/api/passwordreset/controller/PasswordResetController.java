package com.tradingacademy.api.passwordreset.controller;

import com.tradingacademy.api.passwordreset.dto.ForgotPasswordRequest;
import com.tradingacademy.api.passwordreset.dto.ResetPasswordRequest;
import com.tradingacademy.api.passwordreset.service.PasswordResetRateLimiter;
import com.tradingacademy.api.passwordreset.service.PasswordResetService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.Locale;
import java.util.Map;

@RestController
@RequestMapping("/api/auth/password")
public class PasswordResetController {

    private final PasswordResetService service;
    private final PasswordResetRateLimiter limiter;

    public PasswordResetController(
            PasswordResetService service,
            PasswordResetRateLimiter limiter
    ) {
        this.service = service;
        this.limiter = limiter;
    }

    @PostMapping("/forgot")
    public Map<String, String> forgot(
            @Valid @RequestBody ForgotPasswordRequest request,
            HttpServletRequest httpRequest
    ) {
        String email = request.email().strip()
                .toLowerCase(Locale.ROOT);

        limiter.checkForgot(
                httpRequest.getRemoteAddr(),
                PasswordResetService.hash(email)
        );

        service.requestReset(email);

        return Map.of(
                "message",
                "Si un compte actif correspond à cette adresse, "
                        + "vous recevrez un lien de réinitialisation."
        );
    }

    @PostMapping("/reset")
    public Map<String, String> reset(
            @Valid @RequestBody ResetPasswordRequest request,
            HttpServletRequest httpRequest
    ) {
        limiter.checkReset(httpRequest.getRemoteAddr());

        service.resetPassword(request);

        return Map.of(
                "message",
                "Votre mot de passe a été réinitialisé. Reconnectez-vous."
        );
    }
}