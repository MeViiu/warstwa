package pl.warstwa.api.domain.inventory;

import jakarta.persistence.Column;
import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import pl.warstwa.api.domain.common.InvalidOperationException;
import pl.warstwa.api.domain.common.StockUnit;

import java.math.BigDecimal;
import java.util.regex.Pattern;

/** Filament liczony w gramach. Dziedziczy po materiale i dodatkowo jest śledzony kodem QR. */
@Entity
@DiscriminatorValue("FILAMENT")
public class Filament extends ProductionMaterial implements QrTrackable {

    private static final Pattern COLOR_HEX = Pattern.compile("#[0-9A-F]{6}");

    @Enumerated(EnumType.STRING)
    @Column(length = 10)
    private FilamentMaterial material;

    @Column(length = 7)
    private String colorHex;

    @Column(length = 64, unique = true)
    private String qrCode;

    protected Filament() {
    }

    public Filament(String name, FilamentMaterial material, String colorHex,
                    BigDecimal quantityGrams, BigDecimal minGrams, String location) {
        super(name, quantityGrams, minGrams, location);
        describe(material, colorHex, null);
    }

    public final void describe(FilamentMaterial newMaterial, String newColorHex, String newQrCode) {
        if (newMaterial == null) {
            throw new InvalidOperationException("Materiał filamentu jest wymagany");
        }
        String normalizedColor = newColorHex == null ? "" : newColorHex.trim().toUpperCase();
        if (!COLOR_HEX.matcher(normalizedColor).matches()) {
            throw new InvalidOperationException("Kolor musi mieć format #RRGGBB");
        }
        material = newMaterial;
        colorHex = normalizedColor;
        qrCode = newQrCode == null || newQrCode.isBlank() ? null : newQrCode.trim();
    }

    @Override
    public StockUnit unit() {
        return StockUnit.GRAM;
    }

    @Override
    public MaterialKind kind() {
        return MaterialKind.FILAMENT;
    }

    public FilamentMaterial getMaterial() {
        return material;
    }

    public String getColorHex() {
        return colorHex;
    }

    @Override
    public String getQrCode() {
        return qrCode;
    }
}
