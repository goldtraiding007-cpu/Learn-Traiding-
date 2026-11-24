package com.tradingacademy.api.user.service;

import com.tradingacademy.api.exception.AccountOperationNotAllowedException;
import com.tradingacademy.api.exception.EmailAlreadyUsedException;
import com.tradingacademy.api.exception.UserNotFoundException;
import com.tradingacademy.api.invitation.service.InvitationService;
import com.tradingacademy.api.user.dto.CreateUserRequest;
import com.tradingacademy.api.user.dto.UpdateUserRequest;
import com.tradingacademy.api.user.dto.UserResponse;
import com.tradingacademy.api.user.entity.UserAccount;
import com.tradingacademy.api.user.enums.AccountStatus;
import com.tradingacademy.api.user.enums.Role;
import com.tradingacademy.api.user.repository.UserAccountRepository;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;
import java.util.UUID;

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

    @Transactional(readOnly = true)
    public UserResponse getUserById(UUID id) {
        UserAccount user = userAccountRepository
                .findById(id)
                .orElseThrow(UserNotFoundException::new);

        return UserResponse.from(user);
    }

    @Transactional
    public UserResponse updateUser(
            UUID id,
            UpdateUserRequest request,
            String currentAdminEmail
    ) {
        UserAccount user = findUserForUpdate(id);
        UserAccount currentAdmin = findCurrentAdmin(currentAdminEmail);

        boolean editingOwnAccount =
                user.getId().equals(currentAdmin.getId());

        if (editingOwnAccount && request.role() != Role.ADMIN) {
            throw new AccountOperationNotAllowedException(
                    "Vous ne pouvez pas retirer votre propre rôle ADMIN."
            );
        }

        user.setFirstName(request.firstName().strip());
        user.setLastName(request.lastName().strip());
        user.setRole(request.role());

        // L'e-mail, le statut, le mot de passe
        // et les dates restent inchangés.
        userAccountRepository.flush();

        return UserResponse.from(user);
    }

    @Transactional
    public UserResponse disableUser(
            UUID id,
            String currentAdminEmail
    ) {
        UserAccount user = findUserForUpdate(id);
        UserAccount currentAdmin = findCurrentAdmin(currentAdminEmail);

        if (user.getId().equals(currentAdmin.getId())) {
            throw new AccountOperationNotAllowedException(
                    "Vous ne pouvez pas désactiver votre propre compte."
            );
        }

        if (user.getStatus() != AccountStatus.DISABLED) {
            user.setStatus(AccountStatus.DISABLED);
            userAccountRepository.flush();
        }

        return UserResponse.from(user);
    }

    private UserAccount findUserForUpdate(UUID id) {
        return userAccountRepository
                .findByIdForUpdate(id)
                .orElseThrow(UserNotFoundException::new);
    }

    private UserAccount findCurrentAdmin(String email) {
        return userAccountRepository
                .findByEmailIgnoreCase(email)
                .filter(user ->
                        user.getStatus() == AccountStatus.ACTIVE
                                && user.getRole() == Role.ADMIN
                )
                .orElseThrow(() ->
                        new AccessDeniedException(
                                "Cette opération nécessite un administrateur actif."
                        )
                );
    }
}