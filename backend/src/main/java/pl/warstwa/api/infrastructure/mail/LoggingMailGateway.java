package pl.warstwa.api.infrastructure.mail;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import pl.warstwa.api.application.notification.MailGateway;
import pl.warstwa.api.domain.notification.EmailMessage;
import pl.warstwa.api.domain.notification.EmailStatus;

/** Bez serwera pocztowego (praca na własnym komputerze): wiadomość trafia do dziennika serwera. */
public class LoggingMailGateway implements MailGateway {

    private static final Logger LOG = LoggerFactory.getLogger(LoggingMailGateway.class);

    @Override
    public EmailStatus send(EmailMessage message) {
        LOG.info("[e-mail, bez wysyłki] Do: {} | Temat: {}\n{}", message.getRecipient(), message.getSubject(),
                message.getBody());
        return EmailStatus.LOGGED;
    }
}
