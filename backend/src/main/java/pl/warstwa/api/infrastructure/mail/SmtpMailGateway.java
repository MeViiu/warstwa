package pl.warstwa.api.infrastructure.mail;

import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import pl.warstwa.api.application.notification.MailGateway;
import pl.warstwa.api.domain.notification.EmailMessage;
import pl.warstwa.api.domain.notification.EmailStatus;

/** Wysyłka przez serwer SMTP skonfigurowany w {@code spring.mail.*} (hasło tylko ze zmiennej środowiskowej). */
public class SmtpMailGateway implements MailGateway {

    private final JavaMailSender sender;
    private final String from;

    public SmtpMailGateway(JavaMailSender sender, String from) {
        this.sender = sender;
        this.from = from;
    }

    @Override
    public EmailStatus send(EmailMessage message) {
        SimpleMailMessage mail = new SimpleMailMessage();
        mail.setFrom(from);
        mail.setTo(message.getRecipient());
        mail.setSubject(message.getSubject());
        mail.setText(message.getBody());
        sender.send(mail);
        return EmailStatus.SENT;
    }
}
