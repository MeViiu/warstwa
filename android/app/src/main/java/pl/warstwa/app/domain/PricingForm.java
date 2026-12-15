package pl.warstwa.app.domain;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import pl.warstwa.app.data.remote.dto.PricingDto;

/**
 * Formularz cennika druku. Pola są opisane listą {@link #FIELDS}, więc ekran buduje je sam,
 * a reguły poprawności są w jednym miejscu.
 */
public final class PricingForm {

    /** Rodzaj wartości pola: kwota/liczba dziesiętna, liczba całkowita albo kwota, którą można zostawić pustą. */
    public enum Kind { DECIMAL, INTEGER, OPTIONAL_DECIMAL }

    public record Field(String key, String label, Kind kind, String section) {
    }

    private static final String MATERIAL_PREFIX = "filament.";
    private static final String SHIPPING_PREFIX = "shipping.";
    private static final List<String> MATERIALS = Arrays.asList("PLA", "PETG", "ABS", "ASA", "TPU");
    private static final List<String> SHIPPING = Arrays.asList("PARCEL_LOCKER", "COURIER", "PICKUP");

    public static final List<Field> FIELDS = Collections.unmodifiableList(Arrays.asList(
            new Field("filament.PLA", "PLA – zł za kg (puste = nie oferujemy)", Kind.OPTIONAL_DECIMAL, "Filament"),
            new Field("filament.PETG", "PETG – zł za kg", Kind.OPTIONAL_DECIMAL, "Filament"),
            new Field("filament.ABS", "ABS – zł za kg", Kind.OPTIONAL_DECIMAL, "Filament"),
            new Field("filament.ASA", "ASA – zł za kg", Kind.OPTIONAL_DECIMAL, "Filament"),
            new Field("filament.TPU", "TPU – zł za kg", Kind.OPTIONAL_DECIMAL, "Filament"),
            new Field("energyPricePerKwh", "Cena prądu (zł za kWh)", Kind.DECIMAL, "Drukarka i prąd"),
            new Field("printerPowerWatts", "Średni pobór mocy drukarki (W)", Kind.INTEGER, "Drukarka i prąd"),
            new Field("gramsPerHour", "Wydajność drukarki (g na godzinę)", Kind.DECIMAL, "Drukarka i prąd"),
            new Field("machineRatePerHour", "Amortyzacja drukarki (zł za godzinę)", Kind.DECIMAL, "Drukarka i prąd"),
            new Field("wastePercent", "Naddatek na podpory i odpad (%)", Kind.DECIMAL, "Drukarka i prąd"),
            new Field("labourRatePerHour", "Stawka za roboczogodzinę (zł)", Kind.DECIMAL, "Praca i marża"),
            new Field("labourMinutesPerOrder", "Praca na zlecenie (minuty)", Kind.INTEGER, "Praca i marża"),
            new Field("marginPercent", "Marża (%)", Kind.DECIMAL, "Praca i marża"),
            new Field("minimumPrice", "Minimalna wartość zlecenia (zł)", Kind.DECIMAL, "Praca i marża"),
            new Field("buildX", "Stół drukarki X (mm)", Kind.INTEGER, "Stół drukarki"),
            new Field("buildY", "Stół drukarki Y (mm)", Kind.INTEGER, "Stół drukarki"),
            new Field("buildZ", "Wysokość druku Z (mm)", Kind.INTEGER, "Stół drukarki"),
            new Field("printerCount", "Drukarki do zleceń klientów (do terminu realizacji)", Kind.INTEGER, "Stół drukarki"),
            new Field("shipping.PARCEL_LOCKER", "Paczkomat (zł)", Kind.DECIMAL, "Dostawa"),
            new Field("shipping.COURIER", "Kurier (zł)", Kind.DECIMAL, "Dostawa"),
            new Field("shipping.PICKUP", "Odbiór osobisty (zł)", Kind.DECIMAL, "Dostawa"),
            new Field("freeShippingFrom", "Darmowa dostawa od (zł, puste = nigdy)", Kind.OPTIONAL_DECIMAL, "Dostawa")));

    private final Map<String, String> values;

    public PricingForm(Map<String, String> values) {
        this.values = new LinkedHashMap<>(values);
    }

    public static PricingForm from(PricingDto dto) {
        Map<String, String> values = new LinkedHashMap<>();
        for (String material : MATERIALS) {
            values.put(MATERIAL_PREFIX + material, plain(dto.pricePerKg() == null ? null : dto.pricePerKg().get(material)));
        }
        values.put("energyPricePerKwh", plain(dto.energyPricePerKwh()));
        values.put("printerPowerWatts", String.valueOf(dto.printerPowerWatts()));
        values.put("gramsPerHour", plain(dto.gramsPerHour()));
        values.put("machineRatePerHour", plain(dto.machineRatePerHour()));
        values.put("wastePercent", plain(dto.wastePercent()));
        values.put("labourRatePerHour", plain(dto.labourRatePerHour()));
        values.put("labourMinutesPerOrder", String.valueOf(dto.labourMinutesPerOrder()));
        values.put("marginPercent", plain(dto.marginPercent()));
        values.put("minimumPrice", plain(dto.minimumPrice()));
        values.put("buildX", String.valueOf(dto.buildX()));
        values.put("buildY", String.valueOf(dto.buildY()));
        values.put("buildZ", String.valueOf(dto.buildZ()));
        values.put("printerCount", String.valueOf(dto.printerCount()));
        for (String method : SHIPPING) {
            values.put(SHIPPING_PREFIX + method, plain(dto.shippingPrices() == null ? null : dto.shippingPrices().get(method)));
        }
        values.put("freeShippingFrom", plain(dto.freeShippingFrom()));
        return new PricingForm(values);
    }

    public String value(String key) {
        String value = values.get(key);
        return value == null ? "" : value;
    }

    /** Pusty wynik oznacza poprawne dane; w przeciwnym razie komunikat z nazwą pola. */
    public Optional<String> validate() {
        boolean anyMaterial = false;
        for (Field field : FIELDS) {
            String text = value(field.key()).trim();
            if (text.isEmpty()) {
                if (field.kind() != Kind.OPTIONAL_DECIMAL) {
                    return Optional.of("Uzupełnij pole: " + field.label());
                }
                continue;
            }
            BigDecimal number = Numbers.parseDecimal(text);
            if (number == null || number.signum() < 0) {
                return Optional.of("Podaj liczbę 0 lub większą: " + field.label());
            }
            if (field.kind() == Kind.INTEGER && number.stripTrailingZeros().scale() > 0) {
                return Optional.of("Podaj liczbę całkowitą: " + field.label());
            }
            anyMaterial |= field.key().startsWith(MATERIAL_PREFIX);
        }
        if (!anyMaterial) {
            return Optional.of("Podaj cenę przynajmniej jednego filamentu");
        }
        if (decimal("gramsPerHour").signum() == 0) {
            return Optional.of("Wydajność drukarki musi być większa od zera");
        }
        if (integer("printerCount") < 1) {
            return Optional.of("Potrzebna jest co najmniej jedna drukarka");
        }
        return Optional.empty();
    }

    public PricingDto toDto() {
        Map<String, BigDecimal> filament = new LinkedHashMap<>();
        for (String material : MATERIALS) {
            BigDecimal price = optional(MATERIAL_PREFIX + material);
            if (price != null) {
                filament.put(material, price);
            }
        }
        Map<String, BigDecimal> shipping = new LinkedHashMap<>();
        for (String method : SHIPPING) {
            shipping.put(method, decimal(SHIPPING_PREFIX + method));
        }
        return new PricingDto(filament, decimal("energyPricePerKwh"), integer("printerPowerWatts"),
                decimal("machineRatePerHour"), decimal("labourRatePerHour"), integer("labourMinutesPerOrder"),
                decimal("marginPercent"), decimal("minimumPrice"), decimal("gramsPerHour"), decimal("wastePercent"),
                integer("buildX"), integer("buildY"), integer("buildZ"), shipping, optional("freeShippingFrom"),
                integer("printerCount"));
    }

    private BigDecimal decimal(String key) {
        return Numbers.parseDecimal(value(key).trim());
    }

    private BigDecimal optional(String key) {
        return value(key).trim().isEmpty() ? null : decimal(key);
    }

    private int integer(String key) {
        return decimal(key).intValue();
    }

    private static String plain(BigDecimal value) {
        return value == null ? "" : value.stripTrailingZeros().toPlainString().replace('.', ',');
    }
}
