package pl.warstwa.api.domain.quote;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.Embedded;

/**
 * Jedna płyta (stół) z projektu Bambu Studio: klient może zamówić wydruk tylko tej płyty.
 *
 * @param plateNumber numer płyty w projekcie, od 1
 * @param plateName   nazwa nadana w Bambu Studio (może być pusta)
 * @param geometry    objętość i wymiary obiektów leżących na tej płycie
 * @param thumbnail   czy jest podgląd płyty (obrazek z Bambu Studio); null w zleceniach sprzed miniatur
 */
@Embeddable
public record ModelPlate(@Column(nullable = false) int plateNumber,
                         @Column(length = ModelPlate.MAX_NAME) String plateName,
                         @Embedded ModelGeometry geometry,
                         @Column(name = "has_thumbnail") Boolean thumbnail) {

    public static final int MAX_NAME = 60;

    public ModelPlate {
        if (plateNumber < 1) {
            throw new InvalidModelException("Plik 3MF ma płytę z nieprawidłowym numerem");
        }
        if (geometry == null) {
            throw new InvalidModelException("Płyta " + plateNumber + " jest pusta");
        }
        plateName = cleanName(plateName);
    }

    public ModelPlate(int plateNumber, String plateName, ModelGeometry geometry) {
        this(plateNumber, plateName, geometry, false);
    }

    public boolean hasThumbnail() {
        return Boolean.TRUE.equals(thumbnail);
    }

    /** Nazwa tylko do wyświetlenia: bez znaków sterujących i znaczników, skrócona. */
    static String cleanName(String name) {
        if (name == null) {
            return null;
        }
        String clean = name.replaceAll("[^\\p{L}\\p{N} ._()#&+,-]", " ").replaceAll("\\s+", " ").trim();
        if (clean.isEmpty()) {
            return null;
        }
        return clean.length() > MAX_NAME ? clean.substring(0, MAX_NAME) : clean;
    }
}
