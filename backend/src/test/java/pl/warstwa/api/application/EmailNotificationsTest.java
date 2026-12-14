package pl.warstwa.api.application;

import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Pageable;
import pl.warstwa.api.application.notification.EmailDispatcher;
import pl.warstwa.api.application.notification.MailGateway;
import pl.warstwa.api.domain.common.InvalidOperationException;
import pl.warstwa.api.domain.notification.EmailMessage;
import pl.warstwa.api.domain.notification.EmailStatus;
import pl.warstwa.api.infrastructure.persistence.EmailMessageRepository;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class EmailNotificationsTest {

    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-11-06T10:00:00Z"), ZoneOffset.UTC);

    @Test
    void subjectCannotSmuggleHeadersAndRecipientMustBeOneAddress() {
        EmailMessage message = new EmailMessage("anna@example.com", "Zamówienie\r\nBcc: zly@example.com", "treść");

        assertThat(message.getSubject()).isEqualTo("Zamówienie Bcc: zly@example.com").doesNotContain("\n");
        assertThatThrownBy(() -> new EmailMessage("anna@example.com\nBcc: x@y.pl", "Temat", "treść"))
                .isInstanceOf(InvalidOperationException.class);
        assertThatThrownBy(() -> new EmailMessage(" ", "Temat", "treść")).isInstanceOf(InvalidOperationException.class);
        assertThat(new EmailMessage("a@b.pl", "T", "x".repeat(5000)).getBody()).hasSize(4000);
    }

    @Test
    void dispatcherSendsPendingAndRetriesFailuresUntilLimit() {
        EmailMessageRepository repository = mock(EmailMessageRepository.class);
        MailGateway gateway = mock(MailGateway.class);
        EmailMessage ok = new EmailMessage("ok@example.com", "Temat", "treść");
        EmailMessage broken = new EmailMessage("zly@example.com", "Temat", "treść");
        when(repository.findByStatusOrderByIdAsc(eq(EmailStatus.PENDING), any(Pageable.class))).thenReturn(List.of(ok, broken));
        when(gateway.send(ok)).thenReturn(EmailStatus.SENT);
        when(gateway.send(broken)).thenThrow(new IllegalStateException("SMTP niedostępny"));
        EmailDispatcher dispatcher = new EmailDispatcher(repository, gateway, CLOCK);

        assertThat(dispatcher.dispatchPending()).isEqualTo(1);

        assertThat(ok.getStatus()).isEqualTo(EmailStatus.SENT);
        assertThat(ok.getSentAt()).isEqualTo(CLOCK.instant());
        assertThat(broken.getStatus()).isEqualTo(EmailStatus.PENDING);
        assertThat(broken.getAttempts()).isEqualTo(1);
        assertThat(broken.getLastError()).isEqualTo("SMTP niedostępny");
        for (int i = 1; i < EmailMessage.MAX_ATTEMPTS; i++) {
            dispatcher.dispatchPending();
        }
        assertThat(broken.getStatus()).isEqualTo(EmailStatus.FAILED);
    }
}
