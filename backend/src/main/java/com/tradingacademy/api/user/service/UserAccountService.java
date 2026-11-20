package com.tradingacademy.api.user.service;

import com.tradingacademy.api.exception.EmailAlreadyUsedException;
import com.tradingacademy.api.invitation.service.InvitationService;
import com.tradingacademy.api.user.dto.CreateUserRequest;
import com.tradingacademy.api.user.dto.UserResponse;
import com.tradingacademy.api.user.entity.UserAccount;
import com.tradingacademy.api.user.enums.AccountStatus;
import com.tradingacademy.api.user.repository.UserAccountRepository;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;

@Service
public class UserAccountService {

    private final UserAccountRepository userAccountRepository;
    private final InvitationService invitationService;

    public UserAccountService(
            UserAccountRepository userAccountRepository,
            InvitationService invitationService
    ) {
        this.userAccountRepository = userAccountRepository;
        this.invitationService = invitationService;
    }

    @Transactional
    public UserResponse createUser(CreateUserRequest request) {
        String email = request.email()
                .strip()
                .toLowerCase(Locale.ROOT);

        if (userAccountRepository.existsByEmailIgnoreCase(email)) {
            throw new EmailAlreadyUsedException();
        }

        UserAccount user = new UserAccount();

        user.setFirstName(request.firstName().strip());
        user.setLastName(request.lastName().strip());
        user.setEmail(email);
        user.setRole(request.role());
        user.setStatus(AccountStatus.INVITED);

        UserAccount savedUser =
                userAccountRepository.saveAndFlush(user);

        // Nouveau : crée l'invitation dans la même transaction.
        invitationService.createInvitation(savedUser);

        return UserResponse.from(savedUser);
    }

    @Transactional(readOnly = true)
    public List<UserResponse> getAllUsers() {
        return userAccountRepository
                .findAll(Sort.by(Sort.Direction.DESC, "createdAt"))
                .stream()
                .map(UserResponse::from)
                .toList();
    }
}