package com.tradingacademy.api.exception;

import com.tradingacademy.api.formation.exception.*;
import com.tradingacademy.api.invitation.exception.InvalidInvitationException;
import com.tradingacademy.api.passwordreset.exception.InvalidPasswordResetTokenException;
import com.tradingacademy.api.user.exception.AccountOperationNotAllowedException;
import com.tradingacademy.api.user.exception.EmailAlreadyUsedException;
import com.tradingacademy.api.user.exception.UserNotFoundException;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import com.tradingacademy.api.offer.exception.OfferNotFoundException;
import com.tradingacademy.api.offer.exception.OfferOperationNotAllowedException;
import com.tradingacademy.api.offer.exception.OfferValidationException;
import com.tradingacademy.api.offerassignment.exception.OfferAssignmentNotFoundException;
import com.tradingacademy.api.offerassignment.exception.OfferAssignmentOperationNotAllowedException;
import com.tradingacademy.api.access.exception.ClientFormationNotFoundException;
import com.tradingacademy.api.learning.exception.LearningContentNotFoundException;
import com.tradingacademy.api.learning.exception.InvalidPlaybackPositionException;
import com.tradingacademy.api.learning.exception.PlaybackPositionConflictException;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(EmailAlreadyUsedException.class)
    public ResponseEntity<ApiError> handleEmailAlreadyUsed(
            EmailAlreadyUsedException exception,
            HttpServletRequest request
    ) {
        return buildResponse(
                HttpStatus.CONFLICT,
                exception.getMessage(),
                request,
                Map.of()
        );
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiError> handleValidation(
            MethodArgumentNotValidException exception,
            HttpServletRequest request
    ) {
        Map<String, String> fieldErrors = new LinkedHashMap<>();

        exception.getBindingResult()
                .getFieldErrors()
                .forEach(error -> fieldErrors.putIfAbsent(
                        error.getField(),
                        error.getDefaultMessage() != null
                                ? error.getDefaultMessage()
                                : "Valeur invalide"
                ));

        return buildResponse(
                HttpStatus.BAD_REQUEST,
                "Les données envoyées sont invalides.",
                request,
                fieldErrors
        );
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiError> handleInvalidJson(
            HttpMessageNotReadableException exception,
            HttpServletRequest request
    ) {
        return buildResponse(
                HttpStatus.BAD_REQUEST,
                "Corps JSON absent ou invalide. Vérifiez les types et le rôle fourni.",
                request,
                Map.of()
        );
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ApiError> handleDataIntegrity(
            DataIntegrityViolationException exception,
            HttpServletRequest request
    ) {
        // Cas où deux requêtes créent le même e-mail simultanément.
        if (isEmailUniqueViolation(exception)) {
            return buildResponse(
                    HttpStatus.CONFLICT,
                    "Cette adresse e-mail est déjà utilisée.",
                    request,
                    Map.of()
            );
        }

        return buildResponse(
                HttpStatus.CONFLICT,
                "L'opération ne respecte pas une contrainte de données.",
                request,
                Map.of()
        );
    }

    private boolean isEmailUniqueViolation(Throwable exception) {
        Throwable cause = exception;

        while (cause != null) {
            if (cause instanceof org.hibernate.exception.ConstraintViolationException violation) {
                return "ux_users_email".equalsIgnoreCase(
                        violation.getConstraintName()
                );
            }

            cause = cause.getCause();
        }

        return false;
    }

    private ResponseEntity<ApiError> buildResponse(
            HttpStatus status,
            String message,
            HttpServletRequest request,
            Map<String, String> fieldErrors
    ) {
        ApiError error = new ApiError(
                Instant.now(),
                status.value(),
                message,
                request.getRequestURI(),
                fieldErrors
        );

        return ResponseEntity.status(status).body(error);
    }

    @ExceptionHandler(InvalidInvitationException.class)
    public ResponseEntity<ApiError> handleInvalidInvitation(
            InvalidInvitationException exception,
            HttpServletRequest request
    ) {
        return buildResponse(
                HttpStatus.BAD_REQUEST,
                exception.getMessage(),
                request,
                Map.of()
        );
    }

    @ExceptionHandler(InvalidPasswordException.class)
    public ResponseEntity<ApiError> handleInvalidPassword(
            InvalidPasswordException exception,
            HttpServletRequest request
    ) {
        return buildResponse(
                HttpStatus.BAD_REQUEST,
                exception.getMessage(),
                request,
                Map.of("password", exception.getMessage())
        );
    }

    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<ApiError> handleAuthentication(
            AuthenticationException exception,
            HttpServletRequest request
    ) {
        return buildResponse(
                HttpStatus.UNAUTHORIZED,
                "E-mail ou mot de passe incorrect.",
                request,
                Map.of()
        );
    }

    @ExceptionHandler(UserNotFoundException.class)
    public ResponseEntity<ApiError> handleUserNotFound(
            UserNotFoundException exception,
            HttpServletRequest request
    ) {
        return buildResponse(
                HttpStatus.NOT_FOUND,
                exception.getMessage(),
                request,
                Map.of()
        );
    }

    @ExceptionHandler(AccountOperationNotAllowedException.class)
    public ResponseEntity<ApiError> handleAccountOperationNotAllowed(
            AccountOperationNotAllowedException exception,
            HttpServletRequest request
    ) {
        return buildResponse(
                HttpStatus.CONFLICT,
                exception.getMessage(),
                request,
                Map.of()
        );
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ApiError> handleInvalidParameter(
            MethodArgumentTypeMismatchException exception,
            HttpServletRequest request
    ) {
        return buildResponse(
                HttpStatus.BAD_REQUEST,
                "Le paramètre fourni est invalide.",
                request,
                Map.of(
                        exception.getName(),
                        "Format invalide."
                )
        );
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ApiError> handleAccessDenied(
            AccessDeniedException exception,
            HttpServletRequest request
    ) {
        return buildResponse(
                HttpStatus.FORBIDDEN,
                "Vous ne disposez pas des autorisations nécessaires.",
                request,
                Map.of()
        );
    }

    @ExceptionHandler(InvalidPasswordResetTokenException.class)
    public ResponseEntity<ApiError> handleInvalidResetToken(
            InvalidPasswordResetTokenException exception,
            HttpServletRequest request
    ) {
        return buildResponse(
                HttpStatus.BAD_REQUEST,
                exception.getMessage(),
                request,
                Map.of()
        );
    }

    @ExceptionHandler(TooManyRequestsException.class)
    public ResponseEntity<ApiError> handleTooManyRequests(
            TooManyRequestsException exception,
            HttpServletRequest request
    ) {
        return buildResponse(
                HttpStatus.TOO_MANY_REQUESTS,
                exception.getMessage(),
                request,
                Map.of()
        );
    }

    @ExceptionHandler(FormationNotFoundException.class)
    public ResponseEntity<ApiError> handleFormationNotFound(
            FormationNotFoundException exception,
            HttpServletRequest request
    ) {
        return buildResponse(
                HttpStatus.NOT_FOUND,
                exception.getMessage(),
                request,
                Map.of()
        );
    }

    @ExceptionHandler(FormationOperationNotAllowedException.class)
    public ResponseEntity<ApiError> handleFormationOperationNotAllowed(
            FormationOperationNotAllowedException exception,
            HttpServletRequest request
    ) {
        return buildResponse(
                HttpStatus.CONFLICT,
                exception.getMessage(),
                request,
                Map.of()
        );
    }

    @ExceptionHandler(AssignmentOperationNotAllowedException.class)
    public ResponseEntity<ApiError> handleAssignmentOperationNotAllowed(
            AssignmentOperationNotAllowedException exception,
            HttpServletRequest request
    ) {
        return buildResponse(
                HttpStatus.CONFLICT,
                exception.getMessage(),
                request,
                Map.of()
        );
    }

    @ExceptionHandler(ModuleNotFoundException.class)
    public ResponseEntity<ApiError> handleModuleNotFound(
            ModuleNotFoundException exception,
            HttpServletRequest request
    ) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(new ApiError(
                        Instant.now(),
                        HttpStatus.NOT_FOUND.value(),
                        exception.getMessage(),
                        request.getRequestURI(),
                        Map.of()
                ));
    }

    @ExceptionHandler(ModuleOperationNotAllowedException.class)
    public ResponseEntity<ApiError> handleModuleOperationNotAllowed(
            ModuleOperationNotAllowedException exception,
            HttpServletRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(new ApiError(
                        Instant.now(),
                        HttpStatus.CONFLICT.value(),
                        exception.getMessage(),
                        request.getRequestURI(),
                        Map.of()
                ));
    }

    @ExceptionHandler(VideoNotFoundException.class)
    public ResponseEntity<ApiError> handleVideoNotFound(
            VideoNotFoundException exception,
            HttpServletRequest request
    ) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(new ApiError(
                        Instant.now(),
                        HttpStatus.NOT_FOUND.value(),
                        exception.getMessage(),
                        request.getRequestURI(),
                        Map.of()
                ));
    }

    @ExceptionHandler(VideoOperationNotAllowedException.class)
    public ResponseEntity<ApiError> handleVideoOperationNotAllowed(
            VideoOperationNotAllowedException exception,
            HttpServletRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(new ApiError(
                        Instant.now(),
                        HttpStatus.CONFLICT.value(),
                        exception.getMessage(),
                        request.getRequestURI(),
                        Map.of()
                ));
    }

    @ExceptionHandler(FormationRequirementsNotFoundException.class)
    public ResponseEntity<ApiError> handleRequirementsNotFound(
            FormationRequirementsNotFoundException exception,
            HttpServletRequest request
    ) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(new ApiError(
                        Instant.now(),
                        HttpStatus.NOT_FOUND.value(),
                        exception.getMessage(),
                        request.getRequestURI(),
                        Map.of()
                ));
    }

    @ExceptionHandler(FormationRequirementsOperationNotAllowedException.class)
    public ResponseEntity<ApiError> handleRequirementsOperationNotAllowed(
            FormationRequirementsOperationNotAllowedException exception,
            HttpServletRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(new ApiError(
                        Instant.now(),
                        HttpStatus.CONFLICT.value(),
                        exception.getMessage(),
                        request.getRequestURI(),
                        Map.of()
                ));
    }

    @ExceptionHandler(OfferNotFoundException.class)
    public ResponseEntity<ApiError> handleOfferNotFound(
            OfferNotFoundException exception,
            HttpServletRequest request
    ) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(new ApiError(
                        Instant.now(),
                        HttpStatus.NOT_FOUND.value(),
                        exception.getMessage(),
                        request.getRequestURI(),
                        Map.of()
                ));
    }

    @ExceptionHandler(OfferOperationNotAllowedException.class)
    public ResponseEntity<ApiError> handleOfferOperationNotAllowed(
            OfferOperationNotAllowedException exception,
            HttpServletRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(new ApiError(
                        Instant.now(),
                        HttpStatus.CONFLICT.value(),
                        exception.getMessage(),
                        request.getRequestURI(),
                        Map.of()
                ));
    }

    @ExceptionHandler(OfferValidationException.class)
    public ResponseEntity<ApiError> handleOfferValidation(
            OfferValidationException exception,
            HttpServletRequest request
    ) {
        return ResponseEntity.badRequest()
                .body(new ApiError(
                        Instant.now(),
                        HttpStatus.BAD_REQUEST.value(),
                        exception.getMessage(),
                        request.getRequestURI(),
                        exception.getFieldErrors()
                ));
    }

    @ExceptionHandler(OfferAssignmentNotFoundException.class)
    public ResponseEntity<ApiError> handleOfferAssignmentNotFound(
            OfferAssignmentNotFoundException exception,
            HttpServletRequest request
    ) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(new ApiError(
                        Instant.now(),
                        HttpStatus.NOT_FOUND.value(),
                        exception.getMessage(),
                        request.getRequestURI(),
                        Map.of()
                ));
    }

    @ExceptionHandler(OfferAssignmentOperationNotAllowedException.class)
    public ResponseEntity<ApiError> handleOfferAssignmentOperationNotAllowed(
            OfferAssignmentOperationNotAllowedException exception,
            HttpServletRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(new ApiError(
                        Instant.now(),
                        HttpStatus.CONFLICT.value(),
                        exception.getMessage(),
                        request.getRequestURI(),
                        Map.of()
                ));
    }

    @ExceptionHandler(ClientFormationNotFoundException.class)
    public ResponseEntity<ApiError> handleClientFormationNotFound(
            ClientFormationNotFoundException exception,
            HttpServletRequest request
    ) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(new ApiError(
                        Instant.now(),
                        HttpStatus.NOT_FOUND.value(),
                        exception.getMessage(),
                        request.getRequestURI(),
                        Map.of()
                ));
    }

    @ExceptionHandler(LearningContentNotFoundException.class)
    public ResponseEntity<ApiError> handleLearningContentNotFound(
            LearningContentNotFoundException exception,
            HttpServletRequest request
    ) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(new ApiError(
                        Instant.now(),
                        HttpStatus.NOT_FOUND.value(),
                        exception.getMessage(),
                        request.getRequestURI(),
                        Map.of()
                ));
    }

    @ExceptionHandler(PlaybackPositionConflictException.class)
    public ResponseEntity<ApiError> handlePlaybackPositionConflict(
            PlaybackPositionConflictException exception,
            HttpServletRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(new ApiError(
                        Instant.now(),
                        HttpStatus.CONFLICT.value(),
                        exception.getMessage(),
                        request.getRequestURI(),
                        Map.of()
                ));
    }

    @ExceptionHandler(InvalidPlaybackPositionException.class)
    public ResponseEntity<ApiError> handleInvalidPlaybackPosition(
            InvalidPlaybackPositionException exception,
            HttpServletRequest request
    ) {
        return ResponseEntity.badRequest()
                .body(new ApiError(
                        Instant.now(),
                        HttpStatus.BAD_REQUEST.value(),
                        exception.getMessage(),
                        request.getRequestURI(),
                        Map.of(
                                "positionSeconds",
                                exception.getMessage()
                        )
                ));
    }
}