package pl.warstwa.api.infrastructure.printer;

import org.junit.jupiter.api.Test;
import pl.warstwa.api.domain.printer.AmsSlot;
import pl.warstwa.api.domain.printer.ConnectionType;
import pl.warstwa.api.domain.printer.Printer;
import pl.warstwa.api.domain.printer.PrinterSnapshot;
import pl.warstwa.api.domain.printer.PrinterState;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;

class SimulatedPrinterConnectorTest {

    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-11-03T10:00:00Z"), ZoneOffset.UTC);

    @Test
    void simulatedConnectorIsDeterministic() {
        SimulatedPrinterConnector connector = new SimulatedPrinterConnector(CLOCK);
        Printer printer = new Printer("P-04", "X1 Carbon", ConnectionType.SIMULATED);

        PrinterSnapshot first = connector.fetchSnapshot(printer);
        PrinterSnapshot second = connector.fetchSnapshot(printer);

        assertThat(connector.supports(ConnectionType.SIMULATED)).isTrue();
        assertThat(connector.supports(ConnectionType.BAMBU_LAN)).isFalse();
        assertThat(first).isEqualTo(second);
        assertThat(first.state()).isEqualTo(PrinterState.RUNNING);
        assertThat(first.amsSlots()).hasSize(4);
        assertThat(first.amsSlots()).filteredOn(AmsSlot::active).hasSize(1);
        assertThat(first.progressPercent()).isBetween(0, 99);
        assertThat(first.layer()).isEqualTo(first.totalLayers() * first.progressPercent() / 100);
    }
}
