package pl.warstwa.app.data.remote.dto;

/** Wiadomość do klienta ze skrzynki nadawczej serwera. */
public record EmailDto(long id, String recipient, String subject, String body, String status, int attempts,
                       String lastError, String createdAt, String sentAt) {

    public String statusLabel() {
        return switch (status == null ? "" : status) {
            case "SENT" -> "Wysłany";
            case "LOGGED" -> "Bez wysyłki (brak poczty)";
            case "FAILED" -> "Błąd wysyłki";
            default -> "Czeka na wysłanie";
        };
    }

    public boolean problem() {
        return "FAILED".equals(status);
    }
}
