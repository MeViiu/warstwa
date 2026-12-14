package pl.warstwa.api.web.notification;

import org.springframework.data.domain.PageRequest;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import pl.warstwa.api.domain.notification.EmailMessage;
import pl.warstwa.api.domain.notification.EmailStatus;
import pl.warstwa.api.infrastructure.persistence.EmailMessageRepository;
import pl.warstwa.api.infrastructure.security.Roles;

import java.time.Instant;
import java.util.List;

/** Ostatnie wiadomości do klientów: co wyszło, co czeka i co się nie udało. */
@RestController
@RequestMapping("/api/v1/emails")
public class EmailOutboxController {

    static final int LIMIT = 50;

    private final EmailMessageRepository repository;

    public EmailOutboxController(EmailMessageRepository repository) {
        this.repository = repository;
    }

    @GetMapping
    @PreAuthorize(Roles.EMPLOYEES_READ)
    public List<EmailResponse> recent() {
        return repository.findAllByOrderByIdDesc(PageRequest.of(0, LIMIT)).stream().map(EmailResponse::from).toList();
    }

    public record EmailResponse(Long id, String recipient, String subject, String body, EmailStatus status, int attempts,
                                String lastError, Instant createdAt, Instant sentAt) {

        static EmailResponse from(EmailMessage m) {
            return new EmailResponse(m.getId(), m.getRecipient(), m.getSubject(), m.getBody(), m.getStatus(),
                    m.getAttempts(), m.getLastError(), m.getCreatedAt(), m.getSentAt());
        }
    }
}
