package pl.warstwa.desktop.platform;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/** Zasady plików wybieranych i zapisywanych w oknie programu: rozszerzenia, filtry okna i limit rozmiaru. */
public final class FileRules {

    private FileRules() {
    }

    /** Wzorce do filtra okna, np. [".jpg", "PNG"] → ["*.jpg", "*.png"]. */
    public static List<String> patterns(List<String> extensions) {
        return extensions.stream().map(FileRules::normalize).map(e -> "*." + e).toList();
    }

    /** Rozszerzenie z nazwy pliku małymi literami, np. „Projekt.3MF” → „3mf”. */
    public static Optional<String> extension(String fileName) {
        if (fileName == null) {
            return Optional.empty();
        }
        int dot = fileName.lastIndexOf('.');
        if (dot <= 0 || dot == fileName.length() - 1) {
            return Optional.empty();
        }
        return Optional.of(fileName.substring(dot + 1).toLowerCase(Locale.ROOT));
    }

    public static boolean allowed(String fileName, List<String> extensions) {
        return extension(fileName).map(e -> extensions.stream().map(FileRules::normalize).anyMatch(e::equals))
                .orElse(false);
    }

    /**
     * Czyta wybrany plik po sprawdzeniu rozszerzenia i rozmiaru (zanim trafi do pamięci).
     *
     * @throws IllegalArgumentException z komunikatem dla pracownika, gdy plik nie pasuje
     * @throws UncheckedIOException gdy pliku nie da się odczytać
     */
    public static ChosenFile read(Path file, List<String> extensions, long maxBytes) {
        String name = file.getFileName().toString();
        if (!allowed(name, extensions)) {
            throw new IllegalArgumentException("Ten plik nie pasuje: wybierz plik "
                    + String.join(", ", patterns(extensions)) + ".");
        }
        long size;
        try {
            size = Files.size(file);
        } catch (IOException e) {
            throw new UncheckedIOException("Nie udało się odczytać pliku " + name + ".", e);
        }
        if (size > maxBytes) {
            throw new IllegalArgumentException("Plik jest za duży: najwyżej " + megabytes(maxBytes) + " MB.");
        }
        try {
            return new ChosenFile(name, Files.readAllBytes(file));
        } catch (IOException e) {
            throw new UncheckedIOException("Nie udało się odczytać pliku " + name + ".", e);
        }
    }

    static long megabytes(long bytes) {
        return bytes / (1024 * 1024);
    }

    private static String normalize(String extension) {
        String e = extension.toLowerCase(Locale.ROOT);
        return e.startsWith(".") ? e.substring(1) : e;
    }
}
