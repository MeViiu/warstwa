package pl.warstwa.desktop.api;

/** Serwer odmówił albo nie odpowiedział. Komunikat nadaje się do pokazania pracownikowi. */
public class ApiException extends RuntimeException {

    private final int status;

    public ApiException(int status, String message) {
        super(message);
        this.status = status;
    }

    /** Kod HTTP odpowiedzi; 0, gdy serwer w ogóle nie odpowiedział. */
    public int status() {
        return status;
    }
}
