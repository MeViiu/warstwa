package pl.warstwa.desktop.api;

import java.util.Map;

/** Polskie nazwy pól, które serwer zgłasza w błędach walidacji. */
final class FieldNames {

    private static final Map<String, String> LABELS = Map.ofEntries(
            Map.entry("sku", "SKU"),
            Map.entry("name", "nazwa"),
            Map.entry("nameEn", "nazwa angielska"),
            Map.entry("price", "cena"),
            Map.entry("quantity", "stan"),
            Map.entry("minQuantity", "próg"),
            Map.entry("location", "miejsce"),
            Map.entry("description", "opis"),
            Map.entry("descriptionEn", "opis angielski"),
            Map.entry("color", "kolor"),
            Map.entry("colorHex", "kolor"),
            Map.entry("leadTimeDays", "czas wykonania"),
            Map.entry("username", "login"),
            Map.entry("fullName", "imię i nazwisko"),
            Map.entry("password", "hasło"),
            Map.entry("role", "rola"),
            Map.entry("code", "kod"),
            Map.entry("value", "wartość"),
            Map.entry("amount", "kwota"),
            Map.entry("reason", "powód"),
            Map.entry("units", "liczba sztuk"),
            Map.entry("email", "e-mail"),
            Map.entry("phone", "telefon"));

    private FieldNames() {
    }

    static String label(String field) {
        return LABELS.getOrDefault(field, field);
    }
}
