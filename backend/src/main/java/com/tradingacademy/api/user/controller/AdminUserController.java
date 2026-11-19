package com.tradingacademy.api.user.controller;

import com.tradingacademy.api.user.dto.CreateUserRequest;
import com.tradingacademy.api.user.dto.UserResponse;
import com.tradingacademy.api.user.service.UserAccountService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin/users")
@PreAuthorize("hasRole('ADMIN')")
public class AdminUserController {

    private final UserAccountService userAccountService;

    public AdminUserController(UserAccountService userAccountService) {
        this.userAccountService = userAccountService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public UserResponse createUser(
            @Valid @RequestBody CreateUserRequest request
    ) {
        return userAccountService.createUser(request);
    }

    @GetMapping
    public List<UserResponse> getAllUsers() {
        return userAccountService.getAllUsers();
    }
}