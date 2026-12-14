package pl.warstwa.api.domain.notification;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import pl.warstwa.api.domain.common.BaseEntity;
import pl.warstwa.api.domain.common.InvalidOperationException;

import java.time.Clock;
import java.time.Instant;

/**
 * Wiadomość do klienta w skrzynce nadawczej (wzorzec „outbox”): zapisywana w tej samej transakcji co zmiana,
 * której dotyczy, więc wycofana zmiana nie wyśle maila, a awaria poczty nie blokuje zamówienia.
 */
@Entity
@Table(name = "email_outbox", schema = "sprzedaz")
public class EmailMessage extends BaseEntity {

    public static final int MAX_ATTEMPTS = 5;

    @Column(nullable = false, length = 160)
    private String recipient;

    @Column(nullable = false, length = 200)
    private String subject;

    @Column(nullable = false, length = 4000)
    private String body;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private EmailStatus status = EmailStatus.PENDING;

    @Column(nullable = false)
    private int attempts;

    @Column(length = 300)
    private String lastError;

    private Instant sentAt;

    protected EmailMessage() {
    }

    public EmailMessage(String recipient, String subject, String body) {
        if (recipient == null || recipient.isBlank() || recipient.contains("\n") || recipient.contains("\r")) {
            throw new InvalidOperationException("Nieprawidłowy adres odbiorcy");
        }
        this.recipient = recipient.trim();
        this.subject = oneLine(subject);
        this.body = body.length() > 4000 ? body.substring(0, 4000) : body;
    }

    public void markSent(EmailStatus how, Clock clock) {
        status = how;
        sentAt = Instant.now(clock);
        lastError = null;
    }

    public void markFailedAttempt(String error) {
        attempts++;
        lastError = error == null ? "nieznany błąd" : error.substring(0, Math.min(300, error.length()));
        if (attempts >= MAX_ATTEMPTS) {
            status = EmailStatus.FAILED;
        }
    }

    /** Temat w jednej linii: znak nowej linii w nagłówku mógłby dopisać do maila cudze nagłówki. */
    private static String oneLine(String text) {
        String single = text.replaceAll("[\\r\\n]+", " ").trim();
        return single.length() > 200 ? single.substring(0, 200) : single;
    }

    public String getRecipient() {
        return recipient;
    }

    public String getSubject() {
        return subject;
    }

    public String getBody() {
        return body;
    }

    public EmailStatus getStatus() {
        return status;
    }

    public int getAttempts() {
        return attempts;
    }

    public String getLastError() {
        return lastError;
    }

    public Instant getSentAt() {
        return sentAt;
    }
}
