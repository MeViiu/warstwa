package pl.warstwa.api.domain.quote;

import jakarta.persistence.Embeddable;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Arrays;

/**
 * Wymiary i objętość modelu 3D odczytane z pliku.
 *
 * @param volumeMm3 objętość bryły w mm³ (przy kilku częściach: suma)
 * @param sizeX     wymiary prostopadłościanu otaczającego wszystkie części, w mm
 * @param triangles liczba trójkątów siatki (miara złożoności pliku)
 * @param parts     liczba osobnych części na stole (STL ma zawsze jedną; 3MF może mieć kilka)
 */
@Embeddable
public record ModelGeometry(double volumeMm3, double sizeX, double sizeY, double sizeZ, int triangles, Integer parts) {

    private static final double MM3_PER_CM3 = 1000.0;

    public ModelGeometry {
        if (volumeMm3 <= 0 || sizeX <= 0 || sizeY <= 0 || sizeZ <= 0) {
            throw new InvalidModelException("Model nie ma objętości: plik jest pusty albo siatka nie jest zamknięta");
        }
        // Zlecenia zapisane przed obsługą 3MF nie mają tej kolumny.
        parts = parts == null || parts < 1 ? 1 : parts;
    }

    /** Model z jednej części, np. z pliku STL. */
    public ModelGeometry(double volumeMm3, double sizeX, double sizeY, double sizeZ, int triangles) {
        this(volumeMm3, sizeX, sizeY, sizeZ, triangles, 1);
    }

    /** Model przeskalowany przez klienta: wymiary rosną liniowo, objętość z sześcianem skali. */
    public ModelGeometry scaled(double factor) {
        return new ModelGeometry(volumeMm3 * factor * factor * factor, sizeX * factor, sizeY * factor, sizeZ * factor,
                triangles, parts);
    }

    public BigDecimal volumeCm3() {
        return BigDecimal.valueOf(volumeMm3 / MM3_PER_CM3).setScale(2, RoundingMode.HALF_UP);
    }

    /** Czy model zmieści się na stole, jeśli obrócimy go najdłuższym bokiem wzdłuż najdłuższej osi drukarki. */
    public boolean fitsIn(double buildX, double buildY, double buildZ) {
        double[] model = {sizeX, sizeY, sizeZ};
        double[] build = {buildX, buildY, buildZ};
        Arrays.sort(model);
        Arrays.sort(build);
        for (int i = 0; i < model.length; i++) {
            if (model[i] > build[i]) {
                return false;
            }
        }
        return true;
    }
}
