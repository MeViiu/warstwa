package pl.warstwa.desktop.platform;

import java.net.URI;
import java.util.List;
import java.util.Optional;

/**
 * Tryb przeglądarki (np. panel na serwerze w pracowni): linki, pobieranie i wysyłanie plików obsługuje
 * przeglądarka, więc ekrany używają zwykłych odnośników i pól plików, a ta klasa nie jest wołana.
 */
public class BrowserShell implements DesktopShell {

    @Override
    public boolean isNative() {
        return false;
    }

    @Override
    public void openExternal(URI uri) {
        throw new UnsupportedOperationException("W przeglądarce linki otwiera przeglądarka");
    }

    @Override
    public void saveFile(String suggestedName, byte[] content) {
        throw new UnsupportedOperationException("W przeglądarce pliki pobiera przeglądarka");
    }

    @Override
    public Optional<ChosenFile> openFile(String title, List<String> extensions, long maxBytes) {
        throw new UnsupportedOperationException("W przeglądarce pliki wysyła pole wyboru pliku");
    }
}
