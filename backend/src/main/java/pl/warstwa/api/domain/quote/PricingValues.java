package pl.warstwa.api.domain.quote;

import pl.warstwa.api.domain.common.InvalidOperationException;
import pl.warstwa.api.domain.inventory.FilamentMaterial;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;

/**
 * Cennik wydruków na zamówienie i dostawy. Wszystkie kwoty są brutto, w złotych.
 *
 * @param pricePerKg             cena filamentu za kilogram; materiał bez ceny nie jest oferowany klientom
 * @param printerPowerWatts      średni pobór mocy drukarki w trakcie druku
 * @param machineRatePerHour     amortyzacja i serwis drukarki za godzinę pracy
 * @param labourMinutesPerOrder  praca człowieka na zlecenie: przygotowanie, zdjęcie z płyty, obróbka, pakowanie
 * @param gramsPerHour           ile filamentu drukarka zużywa w godzinę przy jakości standardowej
 * @param wastePercent           naddatek na podpory, purge i nieudane próby
 * @param freeShippingFrom       od tej wartości zamówienia dostawa jest darmowa (null = nigdy)
 * @param printerCount           ile drukarek drukuje zlecenia klientów (do szacowania terminu)
 */
public record PricingValues(Map<FilamentMaterial, BigDecimal> pricePerKg,
                            BigDecimal energyPricePerKwh,
                            int printerPowerWatts,
                            BigDecimal machineRatePerHour,
                            BigDecimal labourRatePerHour,
                            int labourMinutesPerOrder,
                            BigDecimal marginPercent,
                            BigDecimal minimumPrice,
                            BigDecimal gramsPerHour,
                            BigDecimal wastePercent,
                            int buildX, int buildY, int buildZ,
                            Map<ShippingMethod, BigDecimal> shippingPrices,
                            BigDecimal freeShippingFrom,
                            int printerCount) {

    public PricingValues {
        pricePerKg = copy(pricePerKg, FilamentMaterial.class);
        shippingPrices = copy(shippingPrices, ShippingMethod.class);
        requireNotNegative(energyPricePerKwh, "Cena prądu");
        requireNotNegative(machineRatePerHour, "Stawka maszynowa");
        requireNotNegative(labourRatePerHour, "Stawka robocizny");
        requireNotNegative(marginPercent, "Marża");
        requireNotNegative(minimumPrice, "Cena minimalna");
        requireNotNegative(wastePercent, "Naddatek materiału");
        if (gramsPerHour == null || gramsPerHour.signum() <= 0) {
            throw new InvalidOperationException("Wydajność drukarki (g/h) musi być większa od zera");
        }
        if (printerPowerWatts < 0 || labourMinutesPerOrder < 0) {
            throw new InvalidOperationException("Moc drukarki i czas pracy nie mogą być ujemne");
        }
        if (buildX <= 0 || buildY <= 0 || buildZ <= 0) {
            throw new InvalidOperationException("Wymiary stołu drukarki muszą być większe od zera");
        }
        pricePerKg.values().forEach(price -> requireNotNegative(price, "Cena filamentu"));
        for (ShippingMethod method : ShippingMethod.values()) {
            requireNotNegative(shippingPrices.get(method), "Cena dostawy " + method);
        }
        if (printerCount < 1) {
            throw new InvalidOperationException("Liczba drukarek musi wynosić co najmniej 1");
        }
        if (freeShippingFrom != null && freeShippingFrom.signum() < 0) {
            throw new InvalidOperationException("Próg darmowej dostawy nie może być ujemny");
        }
    }

    /** Wartości startowe dla pracowni z drukarkami Bambu Lab (stół 256 mm). */
    public static PricingValues defaults() {
        Map<FilamentMaterial, BigDecimal> filament = new EnumMap<>(FilamentMaterial.class);
        filament.put(FilamentMaterial.PLA, new BigDecimal("90"));
        filament.put(FilamentMaterial.PETG, new BigDecimal("95"));
        filament.put(FilamentMaterial.ASA, new BigDecimal("120"));
        filament.put(FilamentMaterial.TPU, new BigDecimal("150"));
        Map<ShippingMethod, BigDecimal> shipping = new EnumMap<>(ShippingMethod.class);
        shipping.put(ShippingMethod.PARCEL_LOCKER, new BigDecimal("14.99"));
        shipping.put(ShippingMethod.COURIER, new BigDecimal("19.99"));
        shipping.put(ShippingMethod.PICKUP, BigDecimal.ZERO);
        return new PricingValues(filament, new BigDecimal("1.10"), 150, new BigDecimal("2.50"), new BigDecimal("60"),
                15, new BigDecimal("35"), new BigDecimal("25"), new BigDecimal("12"), new BigDecimal("10"),
                256, 256, 256, shipping, new BigDecimal("200"), 3);
    }

    public boolean offers(FilamentMaterial material) {
        return pricePerKg.containsKey(material);
    }

    /** Cena dostawy dla zamówienia o danej wartości towaru. */
    public BigDecimal shippingPrice(ShippingMethod method, BigDecimal goodsValue) {
        if (freeShippingFrom != null && goodsValue.compareTo(freeShippingFrom) >= 0) {
            return BigDecimal.ZERO;
        }
        return shippingPrices.get(method);
    }

    private static <K extends Enum<K>> Map<K, BigDecimal> copy(Map<K, BigDecimal> source, Class<K> type) {
        Map<K, BigDecimal> copy = new EnumMap<>(type);
        if (source != null) {
            source.forEach((key, value) -> {
                if (key != null && value != null) {
                    copy.put(key, value);
                }
            });
        }
        return Collections.unmodifiableMap(copy);
    }

    private static void requireNotNegative(BigDecimal value, String label) {
        if (value == null || value.signum() < 0) {
            throw new InvalidOperationException(label + ": podaj wartość 0 lub większą");
        }
    }
}
