package pl.warstwa.api.domain.quote;

import pl.warstwa.api.domain.common.InvalidOperationException;

import java.util.Comparator;
import java.util.List;
import java.util.Map;

/**
 * Wynik odczytu pliku modelu: cała zawartość i, dla projektów Bambu Studio, osobne płyty.
 *
 * @param whole  wszystko, co jest na stole (STL, 3MF bez płyt)
 * @param plates     płyty projektu w kolejności numerów; pusta lista, gdy plik ich nie opisuje
 * @param thumbnails podglądy płyt (PNG już oczyszczone) według numeru płyty
 */
public record ModelAnalysis(ModelGeometry whole, List<ModelPlate> plates, Map<Integer, byte[]> thumbnails) {

    public static final int MAX_PLATES = 50;

    public ModelAnalysis {
        plates = plates == null ? List.of()
                : plates.stream().sorted(Comparator.comparingInt(ModelPlate::plateNumber)).toList();
        if (plates.size() > MAX_PLATES) {
            throw new InvalidModelException("Projekt ma za dużo płyt (najwyżej " + MAX_PLATES + ")");
        }
        if (whole == null && plates.isEmpty()) {
            throw new InvalidModelException("Plik nie zawiera żadnego modelu");
        }
        thumbnails = thumbnails == null ? Map.of() : Map.copyOf(thumbnails);
    }

    public ModelAnalysis(ModelGeometry whole, List<ModelPlate> plates) {
        this(whole, plates, Map.of());
    }

    public static ModelAnalysis single(ModelGeometry geometry) {
        return new ModelAnalysis(geometry, List.of());
    }

    /** Czy klient ma z czego wybierać (co najmniej dwie płyty). */
    public boolean hasPlateChoice() {
        return plates.size() > 1;
    }

    /**
     * Co wyceniamy: {@code null} to wszystkie płyty, liczba to jedna płyta.
     *
     * @throws InvalidOperationException gdy projekt nie ma takiej płyty
     */
    public ModelGeometry geometryFor(Integer plate) {
        return geometryFor(plates, whole, plate);
    }

    /** To samo dla zapisanych płyt; {@code whole} zwracamy, gdy pliku nie podzielono na płyty. */
    public static ModelGeometry geometryFor(List<ModelPlate> plates, ModelGeometry whole, Integer plate) {
        if (plate == null) {
            return plates.isEmpty() ? whole : allPlates(plates);
        }
        return plates.stream().filter(p -> p.plateNumber() == plate).findFirst()
                .map(ModelPlate::geometry)
                .orElseThrow(() -> new InvalidOperationException("Projekt nie ma płyty nr " + plate));
    }

    /**
     * Wszystkie płyty razem: objętość, trójkąty i części się sumują, a wymiary to największe
     * wymiary jednej płyty (każda płyta drukuje się osobno, więc większy stół nie jest potrzebny).
     */
    static ModelGeometry allPlates(List<ModelPlate> plates) {
        double volume = 0;
        double x = 0;
        double y = 0;
        double z = 0;
        int triangles = 0;
        int parts = 0;
        for (ModelPlate plate : plates) {
            ModelGeometry g = plate.geometry();
            volume += g.volumeMm3();
            x = Math.max(x, g.sizeX());
            y = Math.max(y, g.sizeY());
            z = Math.max(z, g.sizeZ());
            triangles += g.triangles();
            parts += g.parts();
        }
        return new ModelGeometry(volume, x, y, z, triangles, parts);
    }
}
