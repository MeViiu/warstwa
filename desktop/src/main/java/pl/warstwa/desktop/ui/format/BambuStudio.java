package pl.warstwa.desktop.ui.format;

import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

/**
 * Otwieranie pliku w Bambu Studio zainstalowanym na komputerze pracowni. Bambu Studio rejestruje
 * w systemie adresy {@code bambustudio://open?file=…} i samo pobiera plik spod podanego adresu.
 */
public final class BambuStudio {

    private BambuStudio() {
    }

    /** Adres do otwarcia w przeglądarce; przyjmuje tylko adresy http(s) pliku. */
    public static String openLink(String fileUrl) {
        URI uri = URI.create(fileUrl);
        if (!"http".equals(uri.getScheme()) && !"https".equals(uri.getScheme()) || uri.getHost() == null) {
            throw new IllegalArgumentException("Bambu Studio pobiera pliki tylko z adresów http(s)");
        }
        return "bambustudio://open?file=" + URLEncoder.encode(fileUrl, StandardCharsets.UTF_8);
    }

    /** Opis wybranej płyty dla operatora, np. „Płyta 2: Obudowa (z 3 w projekcie)”. */
    public static String plateLabel(Integer plate, String plateName, int plateCount) {
        if (plate == null) {
            return plateCount > 1 ? "Wszystkie płyty (" + plateCount + ")" : "Cały plik";
        }
        String name = plateName == null || plateName.isBlank() ? "" : ": " + plateName;
        return "Płyta " + plate + name + (plateCount > 1 ? " (z " + plateCount + " w projekcie)" : "");
    }
}
