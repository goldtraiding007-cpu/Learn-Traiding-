package com.tradingacademy.api.config;

import com.tradingacademy.api.user.entity.UserAccount;
import com.tradingacademy.api.user.enums.AccountStatus;
import com.tradingacademy.api.user.enums.Role;
import com.tradingacademy.api.user.repository.UserAccountRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.util.Locale;

@Component
@ConditionalOnProperty(
        name = "app.bootstrap-admin.enabled",
        havingValue = "true"
)
public class AdminInitializer implements ApplicationRunner {

    private final UserAccountRepository userAccountRepository;
    private final PasswordEncoder passwordEncoder;

    private final String email;
    private final String password;
    private final String firstName;
    private final String lastName;

    public AdminInitializer(
            UserAccountRepository userAccountRepository,
            PasswordEncoder passwordEncoder,

            @Value("${app.bootstrap-admin.email:}")
            String email,

            @Value("${app.bootstrap-admin.password:}")
            String password,

            @Value("${app.bootstrap-admin.first-name:Admin}")
            String firstName,

            @Value("${app.bootstrap-admin.last-name:Trading Academy}")
            String lastName
    ) {
        this.userAccountRepository = userAccountRepository;
        this.passwordEncoder = passwordEncoder;
        this.email = email;
        this.password = password;
        this.firstName = firstName;
        this.lastName = lastName;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        String normalizedEmail = email.strip()
                .toLowerCase(Locale.ROOT);

        if (normalizedEmail.isBlank()) {
            throw new IllegalStateException(
                    "L'e-mail du premier administrateur est obligatoire."
            );
        }

        var existingAccount = userAccountRepository
                .findByEmailIgnoreCase(normalizedEmail);

        if (existingAccount.isPresent()) {
            UserAccount account = existingAccount.get();

            if (account.getRole() != Role.ADMIN
                    || account.getStatus() != AccountStatus.ACTIVE
                    || account.getPasswordHash() == null
                    || account.getPasswordHash().isBlank()) {

                throw new IllegalStateException(
                        "L'e-mail configuré appartient déjà à un compte "
                                + "qui n'est pas un administrateur actif "
                                + "avec un mot de passe."
                );
            }

            // Ne modifie pas le compte ni son mot de passe.
            return;
        }

        int passwordBytes = password
                .getBytes(StandardCharsets.UTF_8)
                .length;

        if (password.isBlank()
                || password.length() < 12
                || passwordBytes > 72) {
            throw new IllegalStateException(
                    "Le mot de passe initial doit contenir au moins "
                            + "12 caractères et ne pas dépasser 72 octets."
            );
        }

        if (firstName.isBlank() || firstName.strip().length() > 100
                || lastName.isBlank() || lastName.strip().length() > 100) {
            throw new IllegalStateException(
                    "Le prénom et le nom doivent contenir "
                            + "entre 1 et 100 caractères."
            );
        }

        UserAccount admin = new UserAccount();

        admin.setEmail(normalizedEmail);
        admin.setFirstName(firstName.strip());
        admin.setLastName(lastName.strip());
        admin.setRole(Role.ADMIN);
        admin.setStatus(AccountStatus.ACTIVE);

        admin.setPasswordHash(
                passwordEncoder.encode(password)
        );

        // firstLoginAt reste vide : aucune connexion n'a encore eu lieu.
        userAccountRepository.saveAndFlush(admin);
    }
}