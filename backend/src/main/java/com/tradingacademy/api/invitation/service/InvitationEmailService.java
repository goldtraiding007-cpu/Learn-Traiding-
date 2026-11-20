package com.tradingacademy.api.invitation.service;

import com.tradingacademy.api.invitation.event.InvitationCreatedEvent;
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
public class InvitationEmailService {

    private static final Logger log =
            LoggerFactory.getLogger(InvitationEmailService.class);

    private final JavaMailSender mailSender;
    private final String from;

    public InvitationEmailService(
            JavaMailSender mailSender,

            @Value("${app.mail.from}")
            String from
    ) {
        this.mailSender = mailSender;
        this.from = from;
    }

    @TransactionalEventListener(
            phase = TransactionPhase.AFTER_COMMIT
    )
    public void sendInvitation(InvitationCreatedEvent event) {
        SimpleMailMessage message = new SimpleMailMessage();

        message.setFrom(from);
        message.setTo(event.email());
        message.setSubject("Votre invitation à Trading Academy");

        message.setText("""
                Bonjour %s,

                Un compte Trading Academy a été créé pour vous.

                Pour définir votre mot de passe, ouvrez ce lien :
                %s

                Ce lien est utilisable une seule fois.
                Il expire le %s (UTC).

                L'équipe Trading Academy
                """.formatted(
                event.firstName(),
                event.invitationUrl(),
                event.expiresAt()
        ));

        try {
            mailSender.send(message);

            log.info(
                    "E-mail d'invitation envoyé. Invitation : {}",
                    event.invitationId()
            );
        } catch (MailException exception) {
            // Le compte est déjà enregistré.
            // Ne pas faire croire au frontend que sa création a échoué.
            log.error(
                    "Échec d'envoi de l'invitation {}. Type : {}",
                    event.invitationId(),
                    exception.getClass().getSimpleName()
            );
        }
    }
}