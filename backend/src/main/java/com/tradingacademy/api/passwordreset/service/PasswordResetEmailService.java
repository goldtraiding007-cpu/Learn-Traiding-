package com.tradingacademy.api.passwordreset.service;

import com.tradingacademy.api.passwordreset.event.PasswordResetRequestedEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Service
public class PasswordResetEmailService {

    private static final Logger log =
            LoggerFactory.getLogger(PasswordResetEmailService.class);

    private final JavaMailSender sender;
    private final String from;

    public PasswordResetEmailService(
            JavaMailSender sender,
            @Value("${app.mail.from}") String from
    ) {
        this.sender = sender;
        this.from = from;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void send(PasswordResetRequestedEvent event) {
        SimpleMailMessage message = new SimpleMailMessage();

        message.setFrom(from);
        message.setTo(event.email());
        message.setSubject("Réinitialisation de votre mot de passe");

        message.setText("""
                Bonjour %s,

                Pour définir un nouveau mot de passe Trading Academy :
                %s

                Ce lien est utilisable une seule fois.
                Il expire le %s (UTC).

                Si vous n'avez pas demandé cette opération,
                ignorez cet e-mail. Votre mot de passe reste inchangé.

                L'équipe Trading Academy
                """.formatted(
                event.firstName(),
                event.resetUrl(),
                event.expiresAt()
        ));

        try {
            sender.send(message);
        } catch (MailException exception) {
            log.error(
                    "Échec d'envoi de réinitialisation {}. Type : {}",
                    event.tokenId(),
                    exception.getClass().getSimpleName()
            );
        }
    }
}