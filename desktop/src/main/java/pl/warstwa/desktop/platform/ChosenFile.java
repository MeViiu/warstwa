package pl.warstwa.desktop.platform;

/** Plik wybrany w systemowym oknie „Otwórz”: nazwa (bez folderu) i zawartość. */
public record ChosenFile(String name, byte[] content) {

    public ChosenFile {
        content = content.clone();
    }

    @Override
    public byte[] content() {
        return content.clone();
    }
}
