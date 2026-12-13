package pl.warstwa.api.domain.printer;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import pl.warstwa.api.domain.common.InvalidOperationException;
import pl.warstwa.api.domain.inventory.Filament;
import pl.warstwa.api.domain.inventory.FilamentMaterial;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PrinterDomainTest {

    @ParameterizedTest
    @CsvSource({
            "RUNNING, RUNNING",
            "running, RUNNING",
            "PAUSE, PAUSED",
            "FINISH, FINISHED",
            "FAILED, FAILED",
            "PREPARE, PREPARING",
            "SLICING, PREPARING",
            "IDLE, IDLE",
            "SOMETHING_NEW, IDLE"
    })
    void mapsBambuGcodeState(String gcodeState, PrinterState expected) {
        assertThat(PrinterState.fromBambuGcodeState(gcodeState)).isEqualTo(expected);
    }

    @Test
    void missingGcodeStateMeansIdle() {
        assertThat(PrinterState.fromBambuGcodeState(null)).isEqualTo(PrinterState.IDLE);
    }

    @Test
    void amsSlotRemainIsUnknownForSpoolsWithoutRfid() {
        AmsSlot thirdParty = new AmsSlot(0, 1, "PLA", "000000FF", AmsSlot.UNKNOWN_REMAIN, false);
        AmsSlot bambu = new AmsSlot(0, 0, "PETG", "0A2CA5FF", 0, true);

        assertThat(thirdParty.remainKnown()).isFalse();
        assertThat(thirdParty.isLow(20)).isFalse();
        assertThat(bambu.remainKnown()).isTrue();
        assertThat(bambu.isLow(20)).isTrue();
        assertThat(new AmsSlot(0, 0, "PETG", "0A2CA5FF", 20, true).isLow(20)).isFalse();
    }

    @Test
    void amsSlotWithoutMaterialIsEmpty() {
        assertThat(new AmsSlot(0, 3, null, null, -1, false).isEmpty()).isTrue();
        assertThat(new AmsSlot(0, 3, " ", null, -1, false).isEmpty()).isTrue();
        assertThat(new AmsSlot(0, 3, "PLA", null, -1, false).isEmpty()).isFalse();
    }

    @Test
    void offlineSnapshotHasNoSlots() {
        Instant now = Instant.parse("2026-11-03T10:00:00Z");

        PrinterSnapshot snapshot = PrinterSnapshot.offline(now);

        assertThat(snapshot.state()).isEqualTo(PrinterState.OFFLINE);
        assertThat(snapshot.amsSlots()).isEmpty();
        assertThat(snapshot.fetchedAt()).isEqualTo(now);
    }

    @Test
    void lanConnectionRequiresHostSerialAndAccessCode() {
        Printer printer = new Printer("P-01", "P1S", ConnectionType.SIMULATED);

        assertThatThrownBy(() -> printer.configureConnection(ConnectionType.BAMBU_LAN, "192.168.30.11", "01P00A", " "))
                .isInstanceOf(InvalidOperationException.class);
        assertThatThrownBy(() -> printer.configureConnection(ConnectionType.BAMBU_LAN, null, "01P00A", "12345678"))
                .isInstanceOf(InvalidOperationException.class);
        assertThatThrownBy(() -> printer.configureConnection(ConnectionType.BAMBU_LAN, "192.168.30.11", "", "12345678"))
                .isInstanceOf(InvalidOperationException.class);

        printer.configureConnection(ConnectionType.BAMBU_LAN, "192.168.30.11", "01P00A", "12345678");

        assertThat(printer.getConnectionType()).isEqualTo(ConnectionType.BAMBU_LAN);
        assertThat(printer.hasAccessCode()).isTrue();
        assertThat(printer.getAccessCode().value()).isEqualTo("12345678");
        assertThat(printer.getHost()).isEqualTo("192.168.30.11");
        assertThat(printer.getSerialNumber()).isEqualTo("01P00A");
    }

    @Test
    void simulatedPrinterNeedsNoConnectionDetails() {
        Printer printer = new Printer(" P-02 ", " P1S ", ConnectionType.SIMULATED);

        printer.configureConnection(ConnectionType.SIMULATED, null, null, null);

        assertThat(printer.hasAccessCode()).isFalse();
        assertThat(printer.getName()).isEqualTo("P-02");
        assertThat(printer.getModel()).isEqualTo("P1S");
    }

    @Test
    void printerNeedsNameAndModel() {
        assertThatThrownBy(() -> new Printer(" ", "P1S", ConnectionType.SIMULATED)).isInstanceOf(InvalidOperationException.class);
        assertThatThrownBy(() -> new Printer("P-01", null, ConnectionType.SIMULATED)).isInstanceOf(InvalidOperationException.class);
    }

    @Test
    void matcherPicksClosestColourOfSameMaterial() {
        Filament navy = filament("PETG granat", FilamentMaterial.PETG, "#0A2CA5");
        Filament sky = filament("PETG błękit", FilamentMaterial.PETG, "#4A90E2");
        Filament plaBlue = filament("PLA niebieski", FilamentMaterial.PLA, "#0A2CA5");
        AmsSlot slot = new AmsSlot(0, 0, "PETG", "0B2DA6FF", 22, true);

        assertThat(new FilamentMatcher().match(slot, List.of(sky, plaBlue, navy))).containsSame(navy);
    }

    @Test
    void matcherIgnoresTooDifferentColoursAndTrashedFilaments() {
        Filament orange = filament("PETG pomarańcz", FilamentMaterial.PETG, "#E2550F");
        Filament navy = filament("PETG granat", FilamentMaterial.PETG, "#0A2CA5");
        navy.softDelete(Clock.systemUTC());
        AmsSlot slot = new AmsSlot(0, 0, "PETG", "0A2CA5FF", 22, true);

        assertThat(new FilamentMatcher().match(slot, List.of(orange, navy))).isEmpty();
    }

    @Test
    void matcherSkipsEmptySlot() {
        Filament navy = filament("PETG granat", FilamentMaterial.PETG, "#0A2CA5");

        assertThat(new FilamentMatcher().match(new AmsSlot(0, 2, null, null, -1, false), List.of(navy))).isEmpty();
        assertThat(new FilamentMatcher().match(new AmsSlot(0, 2, "PETG", null, -1, false), List.of(navy))).isEmpty();
    }

    @Test
    void colourHelpersReadBothFormats() {
        assertThat(FilamentMatcher.toRgb("#0A2CA5")).containsExactly(10, 44, 165);
        assertThat(FilamentMatcher.toRgb("0A2CA5FF")).containsExactly(10, 44, 165);
        assertThat(FilamentMatcher.colorDistance(new int[]{0, 0, 0}, new int[]{3, 4, 0})).isEqualTo(5.0);
    }

    private static Filament filament(String name, FilamentMaterial material, String color) {
        return new Filament(name, material, color, new BigDecimal("500"), BigDecimal.ZERO, null);
    }
}
