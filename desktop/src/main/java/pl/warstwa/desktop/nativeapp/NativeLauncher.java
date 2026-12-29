package pl.warstwa.desktop.nativeapp;

import java.nio.file.Path;
import java.util.Optional;

/**
 * Start programu Warstwa na komputerze (Warstwa.exe). Osobna klasa startowa, bo JavaFX nie pozwala
 * uruchomić klasy dziedziczącej po {@code Application} bezpośrednio z classpath.
 * Gdy program już działa, drugie uruchomienie tylko wysuwa istniejące okno na wierzch.
 */
public final class NativeLauncher {

    private NativeLauncher() {
    }

    public static void main(String[] args) {
        Path folder = NativeSettings.folder(System.getenv(), System.getProperty("user.home"));
        Optional<SingleInstance> instance = SingleInstance.acquire(folder);
        if (instance.isEmpty()) {
            SingleInstance.requestWindow(folder);
            return;
        }
        NativeWindow.launch(args, NativeSettings.newLaunchToken(), folder, instance.get());
    }
}
