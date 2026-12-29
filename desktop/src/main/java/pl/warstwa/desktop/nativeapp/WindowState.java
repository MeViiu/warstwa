package pl.warstwa.desktop.nativeapp;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;
import java.util.Properties;

/**
 * Rozmiar i położenie okna z ostatniego zamknięcia ({@code okno.properties} w folderze programu).
 * Uszkodzony albo nietypowy plik jest pomijany: okno otwiera się wtedy zmaksymalizowane.
 */
public record WindowState(double x, double y, double width, double height, boolean maximized) {

    static final String FILE = "okno.properties";
    static final double MIN_WIDTH = 800;
    static final double MIN_HEIGHT = 560;
    static final double MAX_SIZE = 20_000;

    /** Pierwsze uruchomienie: okno na cały ekran. */
    public static WindowState firstRun() {
        return new WindowState(0, 0, 1400, 900, true);
    }

    public static WindowState load(Path folder) {
        Path file = folder.resolve(FILE);
        if (!Files.isRegularFile(file)) {
            return firstRun();
        }
        Properties properties = new Properties();
        try (Reader reader = Files.newBufferedReader(file)) {
            properties.load(reader);
        } catch (IOException | IllegalArgumentException e) {
            return firstRun();
        }
        return parse(properties).orElseGet(WindowState::firstRun);
    }

    static Optional<WindowState> parse(Properties properties) {
        try {
            WindowState state = new WindowState(number(properties, "x"), number(properties, "y"),
                    number(properties, "szerokosc"), number(properties, "wysokosc"),
                    Boolean.parseBoolean(properties.getProperty("zmaksymalizowane")));
            return state.sensible() ? Optional.of(state) : Optional.empty();
        } catch (NumberFormatException | NullPointerException e) {
            return Optional.empty();
        }
    }

    private static double number(Properties properties, String key) {
        return Double.parseDouble(properties.getProperty(key));
    }

    boolean sensible() {
        return Double.isFinite(x) && Double.isFinite(y) && Math.abs(x) < MAX_SIZE && Math.abs(y) < MAX_SIZE
                && width >= MIN_WIDTH && height >= MIN_HEIGHT && width < MAX_SIZE && height < MAX_SIZE;
    }

    public void save(Path folder) throws IOException {
        Properties properties = new Properties();
        properties.setProperty("x", String.valueOf(x));
        properties.setProperty("y", String.valueOf(y));
        properties.setProperty("szerokosc", String.valueOf(width));
        properties.setProperty("wysokosc", String.valueOf(height));
        properties.setProperty("zmaksymalizowane", String.valueOf(maximized));
        Files.createDirectories(folder);
        try (Writer writer = Files.newBufferedWriter(folder.resolve(FILE))) {
            properties.store(writer, "Okno programu Warstwa");
        }
    }
}
