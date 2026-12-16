package pl.warstwa.app.domain;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.regex.Pattern;

import pl.warstwa.app.data.remote.dto.MaterialRequest;

/** Dane z formularza materiału: walidacja po stronie telefonu przed wysłaniem do serwera. */
public final class MaterialForm {

    public static final List<String> FILAMENT_MATERIALS = Collections.unmodifiableList(Arrays.asList("PLA", "PETG", "ABS", "ASA", "TPU"));
    private static final Pattern COLOR = Pattern.compile("#[0-9A-F]{6}");

    private final String kind;
    private final String name;
    private final String material;
    private final String colorHex;
    private final String category;
    private final String quantity;
    private final String minQuantity;
    private final String location;

    public MaterialForm(String kind, String name, String material, String colorHex, String category,
                        String quantity, String minQuantity, String location) {
        this.kind = kind;
        this.name = name;
        this.material = material;
        this.colorHex = colorHex;
        this.category = category;
        this.quantity = quantity;
        this.minQuantity = minQuantity;
        this.location = location;
    }

    /** Pusty wynik oznacza poprawne dane; w przeciwnym razie komunikat dla użytkownika. */
    public Optional<String> validate() {
        if (isBlank(name)) {
            return Optional.of("Podaj nazwę");
        }
        BigDecimal parsedQuantity = Numbers.parseDecimal(quantity);
        if (parsedQuantity == null || parsedQuantity.signum() < 0) {
            return Optional.of("Stan musi być liczbą nie mniejszą od zera");
        }
        BigDecimal parsedMin = Numbers.parseDecimal(minQuantity);
        if (parsedMin == null || parsedMin.signum() < 0) {
            return Optional.of("Próg minimalny musi być liczbą nie mniejszą od zera");
        }
        if (isFilament()) {
            if (!FILAMENT_MATERIALS.contains(material)) {
                return Optional.of("Wybierz materiał filamentu");
            }
            if (!COLOR.matcher(normalizedColor()).matches()) {
                return Optional.of("Kolor wpisz w formacie #RRGGBB, np. #0A2CA5");
            }
        } else if (parsedQuantity.stripTrailingZeros().scale() > 0) {
            return Optional.of("Akcesoria liczymy w całych sztukach");
        }
        return Optional.empty();
    }

    public MaterialRequest toRequest() {
        BigDecimal parsedQuantity = Numbers.parseDecimal(quantity);
        BigDecimal parsedMin = Numbers.parseDecimal(minQuantity);
        if (isFilament()) {
            return new MaterialRequest(MaterialItem.KIND_FILAMENT, name.trim(), material, normalizedColor(), null,
                    parsedQuantity, parsedMin, blankToNull(location));
        }
        return new MaterialRequest(MaterialItem.KIND_ACCESSORY, name.trim(), null, null, blankToNull(category),
                parsedQuantity, parsedMin, blankToNull(location));
    }

    private boolean isFilament() {
        return MaterialItem.KIND_FILAMENT.equals(kind);
    }

    private String normalizedColor() {
        String color = colorHex == null ? "" : colorHex.trim().toUpperCase(Locale.ROOT);
        return color.startsWith("#") ? color : "#" + color;
    }

    private static String blankToNull(String value) {
        return isBlank(value) ? null : value.trim();
    }

    private static boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }
}
