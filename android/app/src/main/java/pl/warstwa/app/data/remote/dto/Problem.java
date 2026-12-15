package pl.warstwa.app.data.remote.dto;

import java.util.Map;

/** Odpowiedź błędu z serwera (RFC 7807 / ProblemDetail z opcjonalną mapą błędów pól). */
public final class Problem {

    private final String title;
    private final String detail;
    private final Map<String, String> errors;

    public Problem(String detail, Map<String, String> errors) {
        this(null, detail, errors);
    }

    public Problem(String title, String detail, Map<String, String> errors) {
        this.title = title;
        this.detail = detail;
        this.errors = errors;
    }

    public String describe() {
        String main = (detail != null && !detail.isBlank()) ? detail : title;
        if (main == null || main.isBlank()) {
            main = "Wystąpił błąd serwera";
        }
        if (errors == null || errors.isEmpty()) {
            return main;
        }
        StringBuilder sb = new StringBuilder(main);
        for (Map.Entry<String, String> entry : errors.entrySet()) {
            sb.append('\n').append(entry.getKey()).append(": ").append(entry.getValue());
        }
        return sb.toString();
    }
}