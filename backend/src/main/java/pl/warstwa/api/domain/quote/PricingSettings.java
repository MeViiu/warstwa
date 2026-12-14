package pl.warstwa.api.domain.quote;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.MapKeyColumn;
import jakarta.persistence.MapKeyEnumerated;
import jakarta.persistence.Table;
import pl.warstwa.api.domain.common.BaseEntity;
import pl.warstwa.api.domain.inventory.FilamentMaterial;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;

/** Zapisany cennik wydruków i dostawy. W bazie jest jeden taki wiersz. */
@Entity
@Table(name = "pricing_settings", schema = "sprzedaz")
public class PricingSettings extends BaseEntity {

    static final int DEFAULT_PRINTERS = 3;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "pricing_filament", schema = "sprzedaz", joinColumns = @JoinColumn(name = "settings_id"))
    @MapKeyEnumerated(EnumType.STRING)
    @MapKeyColumn(name = "material", length = 10)
    @Column(name = "price_per_kg", precision = 10, scale = 2)
    private Map<FilamentMaterial, BigDecimal> pricePerKg = new HashMap<>();

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "pricing_shipping", schema = "sprzedaz", joinColumns = @JoinColumn(name = "settings_id"))
    @MapKeyEnumerated(EnumType.STRING)
    @MapKeyColumn(name = "method", length = 20)
    @Column(name = "price", precision = 10, scale = 2)
    private Map<ShippingMethod, BigDecimal> shippingPrices = new HashMap<>();

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal energyPricePerKwh;
    @Column(nullable = false)
    private int printerPowerWatts;
    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal machineRatePerHour;
    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal labourRatePerHour;
    @Column(nullable = false)
    private int labourMinutesPerOrder;
    @Column(nullable = false, precision = 6, scale = 2)
    private BigDecimal marginPercent;
    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal minimumPrice;
    @Column(nullable = false, precision = 8, scale = 2)
    private BigDecimal gramsPerHour;
    @Column(nullable = false, precision = 6, scale = 2)
    private BigDecimal wastePercent;
    @Column(nullable = false)
    private int buildX;
    @Column(nullable = false)
    private int buildY;
    @Column(nullable = false)
    private int buildZ;
    @Column(precision = 10, scale = 2)
    private BigDecimal freeShippingFrom;
    /** Kolumna dopuszcza NULL, żeby cennik zapisany przed jej dodaniem nadal się wczytywał. */
    private Integer printerCount;

    protected PricingSettings() {
    }

    public PricingSettings(PricingValues values) {
        apply(values);
    }

    public final void apply(PricingValues values) {
        pricePerKg.clear();
        pricePerKg.putAll(values.pricePerKg());
        shippingPrices.clear();
        shippingPrices.putAll(values.shippingPrices());
        energyPricePerKwh = values.energyPricePerKwh();
        printerPowerWatts = values.printerPowerWatts();
        machineRatePerHour = values.machineRatePerHour();
        labourRatePerHour = values.labourRatePerHour();
        labourMinutesPerOrder = values.labourMinutesPerOrder();
        marginPercent = values.marginPercent();
        minimumPrice = values.minimumPrice();
        gramsPerHour = values.gramsPerHour();
        wastePercent = values.wastePercent();
        buildX = values.buildX();
        buildY = values.buildY();
        buildZ = values.buildZ();
        freeShippingFrom = values.freeShippingFrom();
        printerCount = values.printerCount();
    }

    public PricingValues values() {
        return new PricingValues(pricePerKg, energyPricePerKwh,
                printerPowerWatts, machineRatePerHour, labourRatePerHour, labourMinutesPerOrder, marginPercent,
                minimumPrice, gramsPerHour, wastePercent, buildX, buildY, buildZ,
                shippingPrices, freeShippingFrom, printerCount == null ? DEFAULT_PRINTERS : printerCount);
    }
}
