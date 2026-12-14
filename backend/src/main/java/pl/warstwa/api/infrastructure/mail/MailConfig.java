package pl.warstwa.api.infrastructure.mail;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.mail.javamail.JavaMailSender;
import pl.warstwa.api.application.notification.MailGateway;

/** Prawdziwa poczta, gdy ustawiono {@code spring.mail.host}; w przeciwnym razie maile lądują w dzienniku serwera. */
@Configuration
public class MailConfig {

    @Bean
    public MailGateway mailGateway(ObjectProvider<JavaMailSender> sender,
                                   @Value("${warstwa.mail.from:Pracownia Warstwa <sklep@warstwa.local>}") String from) {
        JavaMailSender available = sender.getIfAvailable();
        return available == null ? new LoggingMailGateway() : new SmtpMailGateway(available, from);
    }
}
