package pl.warstwa.desktop.platform;

import java.net.URI;
import java.util.List;
import java.util.Optional;

/**
 * To, czego ekran nie zrobi sam w oknie programu: otwarcie innego programu (poczta, Bambu Studio)
 * oraz zapis i wybór pliku na dysku przez systemowe okna „Zapisz jako” i „Otwórz”. W przeglądarce robi to przeglądarka.
 */
public interface DesktopShell {

    /** Czy aplikacja działa we własnym oknie programu (a nie w przeglądarce). */
    boolean isNative();

    /** Otwiera adres w programie przypisanym w systemie, np. {@code mailto:} albo {@code bambustudio://}. */
    void openExternal(URI uri);

    /** Systemowe okno „Zapisz jako” z podpowiedzianą nazwą pliku. */
    void saveFile(String suggestedName, byte[] content);

    /**
     * Systemowe okno „Otwórz” z filtrem rozszerzeń. Czeka na wybór pracownika, więc woła się je z wątku
     * zapytania, nie z wątku okna. Pusty wynik, gdy pracownik zamknął okno bez wyboru.
     *
     * @throws IllegalArgumentException gdy plik ma złe rozszerzenie albo jest większy niż {@code maxBytes}
     */
    Optional<ChosenFile> openFile(String title, List<String> extensions, long maxBytes);
}
