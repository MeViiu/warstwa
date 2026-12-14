package pl.warstwa.api.application.notification;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.PageRequest;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pl.warstwa.api.domain.notification.EmailMessage;
import pl.warstwa.api.domain.notification.EmailStatus;
import pl.warstwa.api.infrastructure.persistence.EmailMessageRepository;

import java.time.Clock;
import java.util.List;

/** Wysyła zaległe wiadomości ze skrzynki nadawczej w małych porcjach, z ponawianiem po błędzie. */
@Service
public class EmailDispatcher {

    static final int BATCH = 20;
    private static final Logger LOG = LoggerFactory.getLogger(EmailDispatcher.class);

    private final EmailMessageRepository repository;
    private final MailGateway gateway;
    private final Clock clock;

    public EmailDispatcher(EmailMessageRepository repository, MailGateway gateway, Clock clock) {
        this.repository = repository;
        this.gateway = gateway;
        this.clock = clock;
    }

    @Scheduled(fixedDelayString = "${warstwa.mail.interval:PT30S}", initialDelayString = "PT10S")
    @Transactional
    public int dispatchPending() {
        List<EmailMessage> pending = repository.findByStatusOrderByIdAsc(EmailStatus.PENDING, PageRequest.of(0, BATCH));
        int delivered = 0;
        for (EmailMessage message : pending) {
            try {
                message.markSent(gateway.send(message), clock);
                delivered++;
            } catch (RuntimeException e) {
                LOG.warn("Nie udało się wysłać wiadomości {}: {}", message.getId(), e.getMessage());
                message.markFailedAttempt(e.getMessage());
            }
        }
        return delivered;
    }
}
