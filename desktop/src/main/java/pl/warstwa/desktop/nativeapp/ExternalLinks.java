package pl.warstwa.desktop.nativeapp;

import java.net.URI;
import java.util.Locale;
import java.util.Set;

/**
 * Które adresy okno programu może przekazać innym programom. Tylko poczta, Bambu Studio i zwykłe strony;
 * nic, co uruchamia pliki z dysku ({@code file:}) albo dowolne programy.
 */
public final class ExternalLinks {

    private static final Set<String> ALLOWED = Set.of("mailto", "bambustudio", "http", "https");

    private ExternalLinks() {
    }

    public static boolean allowed(URI uri) {
        String scheme = uri == null ? null : uri.getScheme();
        return scheme != null && ALLOWED.contains(scheme.toLowerCase(Locale.ROOT));
    }

    /** Czy adres należy do interfejsu działającego w tym oknie (wtedy zostaje w oknie). */
    public static boolean internal(String location, String base) {
        return location != null && base != null && (location.equals(base) || location.startsWith(base + "/"));
    }
}
