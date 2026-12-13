package pl.warstwa.api.infrastructure.printer.bambu;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import pl.warstwa.api.domain.printer.AmsSlot;
import pl.warstwa.api.domain.printer.PrinterSnapshot;
import pl.warstwa.api.domain.printer.PrinterState;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Czyta raport, który drukarka Bambu Lab publikuje w temacie {@code device/{serial}/report}.
 * Protokół nie jest oficjalnie udokumentowany, dlatego brakujące pola mają bezpieczne wartości domyślne.
 */
public class BambuReportParser {

    private static final int TRAYS_PER_AMS = 4;

    private final ObjectMapper objectMapper;

    public BambuReportParser(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public Optional<PrinterSnapshot> parse(String payload, Instant fetchedAt) {
        try {
            JsonNode print = objectMapper.readTree(payload).path("print");
            if (!print.has("gcode_state")) {
                return Optional.empty();
            }
            return Optional.of(new PrinterSnapshot(
                    PrinterState.fromBambuGcodeState(print.path("gcode_state").asText()),
                    textOrNull(print, "subtask_name"),
                    print.path("mc_percent").asInt(0),
                    print.path("layer_num").asInt(0),
                    print.path("total_layer_num").asInt(0),
                    print.path("mc_remaining_time").asInt(0),
                    print.path("nozzle_temper").asDouble(0),
                    print.path("bed_temper").asDouble(0),
                    parseAms(print.path("ams")),
                    fetchedAt));
        } catch (JsonProcessingException e) {
            return Optional.empty();
        }
    }

    private static List<AmsSlot> parseAms(JsonNode ams) {
        int activeGlobalTray = ams.path("tray_now").asInt(-1);
        List<AmsSlot> slots = new ArrayList<>();
        for (JsonNode unit : ams.path("ams")) {
            int amsIndex = unit.path("id").asInt(0);
            for (JsonNode tray : unit.path("tray")) {
                int trayIndex = tray.path("id").asInt(0);
                slots.add(new AmsSlot(
                        amsIndex,
                        trayIndex,
                        textOrNull(tray, "tray_type"),
                        textOrNull(tray, "tray_color"),
                        tray.path("remain").asInt(AmsSlot.UNKNOWN_REMAIN),
                        activeGlobalTray == amsIndex * TRAYS_PER_AMS + trayIndex));
            }
        }
        return slots;
    }

    private static String textOrNull(JsonNode node, String field) {
        String value = node.path(field).asText("");
        return value.isBlank() ? null : value;
    }
}
