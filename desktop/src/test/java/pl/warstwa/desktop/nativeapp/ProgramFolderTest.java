package pl.warstwa.desktop.nativeapp;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.Optional;
import java.util.Properties;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Folder programu: jedna kopia naraz, położenie okna i dziennik w pliku. */
class ProgramFolderTest {

    @TempDir
    Path folder;

    @Test
    void secondCopyOnlyAsksTheFirstToShowItsWindow() throws Exception {
        Optional<SingleInstance> first = SingleInstance.acquire(folder.resolve("Warstwa"));
        assertThat(first).isPresent();
        try (SingleInstance running = first.get()) {
            assertThat(SingleInstance.acquire(folder.resolve("Warstwa"))).isEmpty();

            CountDownLatch shown = new CountDownLatch(1);
            running.onWindowRequest(shown::countDown);
            assertThatThrownBy(() -> running.onWindowRequest(() -> { })).isInstanceOf(IllegalStateException.class);
            Files.writeString(folder.resolve("Warstwa").resolve("inny-plik.txt"), "nie prośba");
            SingleInstance.requestWindow(folder.resolve("Warstwa"));
            assertThat(shown.await(10, TimeUnit.SECONDS)).isTrue();
        }
        Optional<SingleInstance> afterClose = SingleInstance.acquire(folder.resolve("Warstwa"));
        assertThat(afterClose).isPresent();
        afterClose.get().close();
    }

    @Test
    void windowComesBackWhereItWas() throws Exception {
        assertThat(WindowState.load(folder)).isEqualTo(WindowState.firstRun());
        assertThat(WindowState.firstRun().maximized()).isTrue();

        WindowState state = new WindowState(-1910.5, 40, 1280, 720, false);
        state.save(folder.resolve("nowy"));
        assertThat(WindowState.load(folder.resolve("nowy"))).isEqualTo(state);

        Files.writeString(folder.resolve(WindowState.FILE), "x=abc\n");
        assertThat(WindowState.load(folder)).isEqualTo(WindowState.firstRun());
        Files.writeString(folder.resolve(WindowState.FILE), "x=\\u00zz\n");
        assertThat(WindowState.load(folder)).isEqualTo(WindowState.firstRun());
    }

    @Test
    void strangeSizesAreIgnored() {
        assertThat(WindowState.parse(props("10", "20", "800", "560", "true"))).contains(new WindowState(10, 20, 800, 560, true));
        assertThat(WindowState.parse(props("10", "20", "799", "600", "false"))).isEmpty();
        assertThat(WindowState.parse(props("10", "20", "1000", "559", "false"))).isEmpty();
        assertThat(WindowState.parse(props("10", "20", "20000", "600", "false"))).isEmpty();
        assertThat(WindowState.parse(props("10", "20", "1000", "20000", "false"))).isEmpty();
        assertThat(WindowState.parse(props("20000", "20", "1000", "600", "false"))).isEmpty();
        assertThat(WindowState.parse(props("10", "-20000", "1000", "600", "false"))).isEmpty();
        assertThat(WindowState.parse(props("NaN", "0", "1000", "600", "false"))).isEmpty();
        assertThat(WindowState.parse(props("0", "Infinity", "1000", "600", "false"))).isEmpty();
        assertThat(WindowState.parse(new Properties())).isEmpty();
        assertThat(WindowState.parse(props("19999", "-19999", "19999", "19999", "x")))
                .contains(new WindowState(19999, -19999, 19999, 19999, false));
    }

    private static Properties props(String x, String y, String width, String height, String maximized) {
        Properties properties = new Properties();
        properties.setProperty("x", x);
        properties.setProperty("y", y);
        properties.setProperty("szerokosc", width);
        properties.setProperty("wysokosc", height);
        properties.setProperty("zmaksymalizowane", maximized);
        return properties;
    }

    @Test
    void folderAndLogLiveInTheUsersAppData() {
        assertThat(NativeSettings.folder(Map.of("APPDATA", "C:\\Users\\Ania\\AppData\\Roaming"), "C:\\Users\\Ania"))
                .isEqualTo(Path.of("C:\\Users\\Ania\\AppData\\Roaming", "Warstwa"));
        assertThat(NativeSettings.folder(Map.of(), "/home/ania")).isEqualTo(Path.of("/home/ania", ".warstwa"));
        assertThat(NativeSettings.folder(Map.of("APPDATA", " "), "/home/ania")).isEqualTo(Path.of("/home/ania", ".warstwa"));
        assertThat(NativeSettings.logFile("C:\\Dane\\Warstwa")).isEqualTo("C:/Dane/Warstwa/logs/warstwa.log");

        Map<String, Object> settings = NativeSettings.properties("k".repeat(43), "C:\\Dane\\Warstwa");
        assertThat(settings).containsEntry("logging.file.name", "C:/Dane/Warstwa/logs/warstwa.log")
                .containsEntry("logging.logback.rollingpolicy.max-file-size", "5MB")
                .containsEntry("logging.logback.rollingpolicy.max-history", "14");
        assertThat(NativeSettings.properties("k".repeat(43), null)).doesNotContainKey("logging.file.name");
    }
}
