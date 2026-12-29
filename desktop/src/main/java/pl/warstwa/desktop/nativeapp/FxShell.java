package pl.warstwa.desktop.nativeapp;

import javafx.application.HostServices;
import javafx.application.Platform;
import javafx.scene.control.Alert;
import javafx.stage.FileChooser;
import javafx.stage.Window;
import pl.warstwa.desktop.platform.ChosenFile;
import pl.warstwa.desktop.platform.DesktopShell;
import pl.warstwa.desktop.platform.FileRules;

import java.io.File;
import java.io.IOException;
import java.net.URI;
import java.nio.file.Files;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.function.Supplier;

/**
 * Powłoka okna programu: systemowe okna „Zapisz jako” i „Otwórz” oraz otwieranie poczty albo Bambu Studio.
 * Pliki z dysku wybiera się tutaj, a nie polem formularza, bo silnik okna (WebView) nie wysyła wybranych plików.
 */
public class FxShell implements DesktopShell {

    private final HostServices hostServices;
    private final Supplier<Window> owner;

    public FxShell(HostServices hostServices, Supplier<Window> owner) {
        this.hostServices = hostServices;
        this.owner = owner;
    }

    @Override
    public boolean isNative() {
        return true;
    }

    @Override
    public void openExternal(URI uri) {
        if (!ExternalLinks.allowed(uri)) {
            throw new IllegalArgumentException("Tego adresu program nie otwiera: " + uri.getScheme());
        }
        hostServices.showDocument(uri.toString());
    }

    @Override
    public void saveFile(String suggestedName, byte[] content) {
        byte[] copy = content.clone();
        Platform.runLater(() -> {
            FileChooser chooser = new FileChooser();
            chooser.setTitle("Zapisz plik");
            chooser.setInitialFileName(suggestedName);
            FileRules.extension(suggestedName).ifPresent(extension -> chooser.getExtensionFilters().add(
                    new FileChooser.ExtensionFilter("Plik ." + extension, FileRules.patterns(List.of(extension)))));
            startIn(chooser, "Downloads");
            File target = chooser.showSaveDialog(owner.get());
            if (target == null) {
                return;
            }
            try {
                Files.write(target.toPath(), copy);
            } catch (IOException e) {
                Alert alert = new Alert(Alert.AlertType.ERROR, "Nie udało się zapisać pliku: " + e.getMessage());
                alert.initOwner(owner.get());
                alert.showAndWait();
            }
        });
    }

    @Override
    public Optional<ChosenFile> openFile(String title, List<String> extensions, long maxBytes) {
        if (Platform.isFxApplicationThread()) {
            throw new IllegalStateException("Okno „Otwórz” woła się z wątku zapytania, nie z wątku okna");
        }
        CompletableFuture<File> choice = new CompletableFuture<>();
        Platform.runLater(() -> {
            try {
                FileChooser chooser = new FileChooser();
                chooser.setTitle(title);
                List<String> patterns = FileRules.patterns(extensions);
                chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter(String.join(", ", patterns), patterns));
                startIn(chooser, "Pictures");
                choice.complete(chooser.showOpenDialog(owner.get()));
            } catch (RuntimeException e) {
                choice.completeExceptionally(e);
            }
        });
        File file = choice.join();
        return file == null ? Optional.empty() : Optional.of(FileRules.read(file.toPath(), extensions, maxBytes));
    }

    private static void startIn(FileChooser chooser, String folder) {
        File start = new File(System.getProperty("user.home"), folder);
        if (start.isDirectory()) {
            chooser.setInitialDirectory(start);
        }
    }
}
