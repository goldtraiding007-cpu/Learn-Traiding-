package com.tradingacademy.api.user.service;

import com.tradingacademy.api.user.exception.AccountOperationNotAllowedException;
import com.tradingacademy.api.user.exception.EmailAlreadyUsedException;
import com.tradingacademy.api.user.exception.UserNotFoundException;
import com.tradingacademy.api.invitation.service.InvitationService;
import com.tradingacademy.api.user.dto.CreateUserRequest;
import com.tradingacademy.api.user.dto.UpdateUserRequest;
import com.tradingacademy.api.user.dto.UserResponse;
import com.tradingacademy.api.user.entity.UserAccount;
import com.tradingacademy.api.user.enums.AccountStatus;
import com.tradingacademy.api.user.enums.Role;
import com.tradingacademy.api.user.repository.UserAccountRepository;
import com.tradingacademy.api.offerassignment.service.ClientOfferAssignmentService;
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
    private final ClientOfferAssignmentService offerAssignments;

    public UserAccountService(
            UserAccountRepository userAccountRepository,
            InvitationService invitationService,
            ClientOfferAssignmentService offerAssignments
    ) {
        this.userAccountRepository = userAccountRepository;
        this.invitationService = invitationService;
        this.offerAssignments = offerAssignments;
    }

    @Transactional
    public UserResponse create(
            CreateUserRequest request,
            String authenticatedEmail
    ) {
        String normalizedEmail = request.email()
                .trim()
                .toLowerCase(java.util.Locale.ROOT);

        if (
                request.offerAssignment() != null
                        && !"USER".equals(request.role().name())
        ) {
            throw new com.tradingacademy.api.offerassignment.exception
                    .OfferAssignmentOperationNotAllowedException(
                    "L'attribution d'une offre est réservée "
                            + "aux comptes de rôle USER."
            );
        }

        if (userAccountRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            // Conserve ici ton exception EmailAlreadyUsedException
            // existante et son constructeur actuel.
            throw new EmailAlreadyUsedException(normalizedEmail);
        }

        UserAccount account = new UserAccount();

        account.setFirstName(request.firstName().trim());
        account.setLastName(request.lastName().trim());
        account.setEmail(normalizedEmail);
        account.setRole(request.role());
        account.setStatus(AccountStatus.INVITED);

        UserAccount savedUser = userAccountRepository.saveAndFlush(account);

        if (request.offerAssignment() != null) {
            offerAssignments.assign(
                    savedUser.getId(),
                    request.offerAssignment(),
                    authenticatedEmail
            );
        }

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