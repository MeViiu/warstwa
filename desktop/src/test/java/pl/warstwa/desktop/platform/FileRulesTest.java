package pl.warstwa.desktop.platform;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Pliki z dysku w oknie programu: rozszerzenia, filtry okna i limit rozmiaru sprawdzany przed odczytem. */
class FileRulesTest {

    private static final List<String> PHOTOS = List.of("jpg", ".JPEG", "png");

    @TempDir
    Path folder;

    @Test
    void filtersAndExtensions() {
        assertThat(FileRules.patterns(PHOTOS)).containsExactly("*.jpg", "*.jpeg", "*.png");
        assertThat(FileRules.extension("D-1-Projekt.3MF")).contains("3mf");
        assertThat(FileRules.extension("archiwum.tar.gz")).contains("gz");
        assertThat(FileRules.extension(".png")).isEmpty();
        assertThat(FileRules.extension("bez-kropki.")).isEmpty();
        assertThat(FileRules.extension("bez")).isEmpty();
        assertThat(FileRules.extension(null)).isEmpty();
        assertThat(FileRules.allowed("Zdjecie.JPEG", PHOTOS)).isTrue();
        assertThat(FileRules.allowed("zdjecie.png.exe", PHOTOS)).isFalse();
        assertThat(FileRules.allowed("png", PHOTOS)).isFalse();
    }

    @Test
    void readsOnlyAllowedFilesUpToTheLimit() throws Exception {
        Path photo = Files.write(folder.resolve("brelok.PNG"), new byte[]{1, 2, 3});
        ChosenFile chosen = FileRules.read(photo, PHOTOS, 3);
        assertThat(chosen.name()).isEqualTo("brelok.PNG");
        assertThat(chosen.content()).containsExactly(1, 2, 3);

        assertThatThrownBy(() -> FileRules.read(photo, PHOTOS, 2)).isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Plik jest za duży: najwyżej 0 MB.");
        assertThat(FileRules.megabytes(10L * 1024 * 1024)).isEqualTo(10);
        Path script = Files.write(folder.resolve("zdjecie.png.bat"), new byte[]{1});
        assertThatThrownBy(() -> FileRules.read(script, PHOTOS, 10)).isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Ten plik nie pasuje: wybierz plik *.jpg, *.jpeg, *.png.");
        assertThatThrownBy(() -> FileRules.read(folder.resolve("brak.png"), PHOTOS, 10))
                .isInstanceOf(UncheckedIOException.class).hasMessageContaining("brak.png");
    }

    @Test
    void chosenFileKeepsItsOwnCopy() {
        byte[] bytes = {1, 2};
        ChosenFile chosen = new ChosenFile("a.png", bytes);
        bytes[0] = 9;
        chosen.content()[1] = 9;
        assertThat(chosen.content()).containsExactly(1, 2);
    }
}
