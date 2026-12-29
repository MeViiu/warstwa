package pl.warstwa.desktop.ui.format;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Polskie nazwy wartości z serwera (kategorie, materiały, statusy). Nieznana wartość zostaje bez zmian. */
public final class Labels {

    public static final List<String> CATEGORIES = List.of("KEYRINGS", "HOME", "PLANTERS", "LAMPS", "ORGANIZERS",
            "GADGETS");
    public static final List<String> FILAMENTS = List.of("PLA", "PETG", "ABS", "ASA", "TPU");
    public static final List<String> SHIPPING = List.of("PARCEL_LOCKER", "COURIER", "PICKUP");
    public static final List<String> DISCOUNT_TYPES = List.of("PERCENT", "AMOUNT");
    public static final List<String> DISCOUNT_SCOPES = List.of("ALL", "SHOP", "PRINT");

    private static final Map<String, String> TEXT = new LinkedHashMap<>();

    static {
        TEXT.put("KEYRINGS", "Breloki");
        TEXT.put("HOME", "Dom");
        TEXT.put("PLANTERS", "Doniczki");
        TEXT.put("LAMPS", "Lampy");
        TEXT.put("ORGANIZERS", "Organizery");
        TEXT.put("GADGETS", "Gadżety");
        TEXT.put("PARCEL_LOCKER", "Paczkomat");
        TEXT.put("COURIER", "Kurier");
        TEXT.put("PICKUP", "Odbiór osobisty");
        TEXT.put("PERCENT", "Procent");
        TEXT.put("AMOUNT", "Kwota");
        TEXT.put("ALL", "Sklep i druk z pliku");
        TEXT.put("SHOP", "Sklep");
        TEXT.put("PRINT", "Druk z pliku");
        TEXT.put("FILAMENT", "Filament");
        TEXT.put("ACCESSORY", "Akcesorium");
        TEXT.put("IDLE", "Wolna");
        TEXT.put("PREPARING", "Przygotowanie");
        TEXT.put("RUNNING", "Drukuje");
        TEXT.put("PAUSED", "Wstrzymana");
        TEXT.put("FINISHED", "Zakończyła");
        TEXT.put("FAILED", "Błąd");
        TEXT.put("OFFLINE", "Brak łączności");
        TEXT.put("SENT", "Wysłany");
        TEXT.put("LOGGED", "Bez wysyłki (brak poczty)");
        TEXT.put("PENDING", "Czeka na wysłanie");
        TEXT.put("ONLINE", "online");
        TEXT.put("MANUAL", "ręcznie");
    }

    private Labels() {
    }

    /** Czy wartość jest na liście; brak wartości (null) to po prostu „nie” (List.of nie przyjmuje null). */
    public static boolean isOneOf(List<String> values, String value) {
        return value != null && values.contains(value);
    }

    public static String of(String value) {
        if (value == null) {
            return "–";
        }
        return TEXT.getOrDefault(value, value);
    }
}
