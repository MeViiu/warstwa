package pl.warstwa.api.infrastructure.printer;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import pl.warstwa.api.domain.printer.AmsSlot;
import pl.warstwa.api.domain.printer.ConnectionType;
import pl.warstwa.api.domain.printer.Printer;
import pl.warstwa.api.domain.printer.PrinterSnapshot;
import pl.warstwa.api.domain.printer.PrinterState;
import pl.warstwa.api.infrastructure.printer.bambu.BambuLanConnector;
import pl.warstwa.api.infrastructure.printer.bambu.BambuReportParser;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

class PrinterConnectorsTest {

    private static final Instant NOW = Instant.parse("2026-11-03T10:00:00Z");
    private static final Clock CLOCK = Clock.fixed(NOW, ZoneOffset.UTC);

    private static final String REPORT = """
            {"print": {
              "gcode_state": "RUNNING",
              "subtask_name": "obudowa_rpi5",
              "mc_percent": 63, "mc_remaining_time": 124,
              "layer_num": 98, "total_layer_num": 155,
              "nozzle_temper": 250.0, "bed_temper": 80.5,
              "ams": {
                "tray_now": "5",
                "ams": [
                  {"id": "0", "tray": [
                    {"id": "0", "tray_type": "PETG", "tray_color": "0A2CA5FF", "remain": 22},
                    {"id": "1", "tray_type": "PLA", "tray_color": "000000FF", "remain": -1}
                  ]},
                  {"id": "1", "tray": [
                    {"id": "0", "tray_type": "", "tray_color": ""},
                    {"id": "1", "tray_type": "TPU", "tray_color": "F2F2F2FF", "remain": 80}
                  ]}
                ]
              }
            }}
            """;

    private final BambuReportParser parser = new BambuReportParser(new ObjectMapper());

    @Test
    void parsesFullBambuReport() {
        PrinterSnapshot snapshot = parser.parse(REPORT, NOW).orElseThrow();

        assertThat(snapshot.state()).isEqualTo(PrinterState.RUNNING);
        assertThat(snapshot.jobName()).isEqualTo("obudowa_rpi5");
        assertThat(snapshot.progressPercent()).isEqualTo(63);
        assertThat(snapshot.remainingMinutes()).isEqualTo(124);
        assertThat(snapshot.layer()).isEqualTo(98);
        assertThat(snapshot.totalLayers()).isEqualTo(155);
        assertThat(snapshot.nozzleTemperature()).isEqualTo(250.0);
        assertThat(snapshot.bedTemperature()).isEqualTo(80.5);
        assertThat(snapshot.fetchedAt()).isEqualTo(NOW);
        assertThat(snapshot.amsSlots()).containsExactly(
                new AmsSlot(0, 0, "PETG", "0A2CA5FF", 22, false),
                new AmsSlot(0, 1, "PLA", "000000FF", -1, false),
                new AmsSlot(1, 0, null, null, -1, false),
                new AmsSlot(1, 1, "TPU", "F2F2F2FF", 80, true));
    }

    @Test
    void ignoresMessagesWithoutPrintState() {
        assertThat(parser.parse("{\"print\": {\"command\": \"push_status\"}}", NOW)).isEmpty();
        assertThat(parser.parse("{\"info\": {}}", NOW)).isEmpty();
    }

    @Test
    void ignoresInvalidJson() {
        assertThat(parser.parse("not json", NOW)).isEmpty();
    }

    @Test
    void reportWithoutAmsHasNoSlots() {
        Optional<PrinterSnapshot> snapshot = parser.parse("{\"print\": {\"gcode_state\": \"IDLE\"}}", NOW);

        assertThat(snapshot).hasValueSatisfying(value -> {
            assertThat(value.state()).isEqualTo(PrinterState.IDLE);
            assertThat(value.amsSlots()).isEmpty();
            assertThat(value.jobName()).isNull();
        });
    }

    @Test
    void lanConnectorRefusesAddressOutsidePrinterNetwork() {
        BambuLanConnector connector = new BambuLanConnector(new ObjectMapper(),
                new PrinterProperties("192.168.30.0/24", Duration.ofMillis(200)), CLOCK);
        Printer printer = new Printer("P-01", "P1S", ConnectionType.BAMBU_LAN);
        printer.configureConnection(ConnectionType.BAMBU_LAN, "10.0.0.5", "01P00A", "12345678");

        PrinterSnapshot snapshot = connector.fetchSnapshot(printer);

        assertThat(connector.supports(ConnectionType.BAMBU_LAN)).isTrue();
        assertThat(connector.supports(ConnectionType.SIMULATED)).isFalse();
        assertThat(snapshot.state()).isEqualTo(PrinterState.OFFLINE);
        assertThat(snapshot.fetchedAt()).isEqualTo(NOW);
    }
}
