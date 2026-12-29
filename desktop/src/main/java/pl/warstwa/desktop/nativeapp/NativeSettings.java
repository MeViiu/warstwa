package pl.warstwa.desktop.nativeapp;

import java.nio.file.Path;
import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.LinkedHashMap;
import java.util.Map;

/** Ustawienia serwera interfejsu w programie na komputer: tylko ten komputer, losowy port i klucz okna. */
public final class NativeSettings {

    private NativeSettings() {
    }

    /** Folder programu na ustawienia, dziennik i stan okna, zwykle {@code %APPDATA%\Warstwa}. */
    public static Path folder(Map<String, String> environment, String home) {
        String appData = environment.get("APPDATA");
        return appData == null || appData.isBlank() ? Path.of(home, ".warstwa") : Path.of(appData, "Warstwa");
    }

    /** Plik dziennika w folderze programu. */
    public static String logFile(String folder) {
        return folder.replace('\\', '/') + "/logs/warstwa.log";
    }

    /** Klucz okna losowany przy każdym uruchomieniu (256 bitów). */
    public static String newLaunchToken() {
        byte[] bytes = new byte[32];
        new SecureRandom().nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    /**
     * Ustawienia jako argumenty wiersza poleceń: mają pierwszeństwo przed {@code application.yml}
     * (np. port 8083 z trybu przeglądarki), a argumenty podane przy starcie programu zostają na końcu.
     */
    public static String[] arguments(String[] given, Map<String, Object> properties) {
        List<String> all = new ArrayList<>();
        properties.forEach((key, value) -> all.add("--" + key + "=" + value));
        all.addAll(List.of(given));
        return all.toArray(String[]::new);
    }

    /**
     * @param configDir folder z własnymi ustawieniami (np. adres serwera Warstwa), zwykle
     *                  {@code %APPDATA%\Warstwa}; plik {@code application.yml} w nim jest opcjonalny
     */
    public static Map<String, Object> properties(String launchToken, String configDir) {
        Map<String, Object> properties = new LinkedHashMap<>();
        properties.put("server.address", "127.0.0.1");
        properties.put("server.port", "0");
        properties.put("warstwa.desktop.launch-token", launchToken);
        properties.put("vaadin.launch-browser", "false");
        if (configDir != null && !configDir.isBlank()) {
            String folder = configDir.replace('\\', '/');
            properties.put("spring.config.additional-location", "optional:file:" + folder + "/");
            // Program nie ma konsoli: błędy trafiają do pliku (najwyżej 14 plików po 5 MB).
            properties.put("logging.file.name", logFile(folder));
            properties.put("logging.logback.rollingpolicy.max-file-size", "5MB");
            properties.put("logging.logback.rollingpolicy.max-history", "14");
        }
        return properties;
    }
}
