package com.tradingacademy.api.user.controller;

import com.tradingacademy.api.user.dto.CreateUserRequest;
import com.tradingacademy.api.user.dto.UpdateUserRequest;
import com.tradingacademy.api.user.dto.UserResponse;
import com.tradingacademy.api.user.service.UserAccountService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/admin/users")
@PreAuthorize("hasRole('ADMIN')")
public class AdminUserController {

    private final UserAccountService userAccountService;

    public AdminUserController(
            UserAccountService userAccountService
    ) {
        this.userAccountService = userAccountService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public UserResponse create(
            @Valid @RequestBody CreateUserRequest request,
            Authentication authentication
    ) {
        return userAccountService.create(
                request,
                authentication.getName()
        );
    }

    @GetMapping
    public List<UserResponse> getAllUsers() {
        return userAccountService.getAllUsers();
    }

    @GetMapping("/{id}")
    public UserResponse getUserById(
            @PathVariable("id") UUID id
    ) {
        return userAccountService.getUserById(id);
    }

    @PutMapping("/{id}")
    public UserResponse updateUser(
            @PathVariable("id") UUID id,
            @Valid @RequestBody UpdateUserRequest request,
            Authentication authentication
    ) {
        return userAccountService.updateUser(
                id,
                request,
                authentication.getName()
        );
    }

    @PatchMapping("/{id}/disable")
    public UserResponse disableUser(
            @PathVariable("id") UUID id,
            Authentication authentication
    ) {
        return userAccountService.disableUser(
                id,
                authentication.getName()
        );
    }
}