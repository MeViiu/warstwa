package pl.warstwa.api.infrastructure.printer;

import org.springframework.stereotype.Component;
import pl.warstwa.api.domain.printer.AmsSlot;
import pl.warstwa.api.domain.printer.ConnectionType;
import pl.warstwa.api.domain.printer.Printer;
import pl.warstwa.api.domain.printer.PrinterConnector;
import pl.warstwa.api.domain.printer.PrinterSnapshot;
import pl.warstwa.api.domain.printer.PrinterState;

import java.time.Clock;
import java.time.Instant;
import java.util.List;

/**
 * Drukarka symulowana na potrzeby testów i pracy bez sprzętu.
 * Wynik zależy tylko od id drukarki i zegara, więc testy są powtarzalne.
 */
@Component
public class SimulatedPrinterConnector implements PrinterConnector {

    private static final int CYCLE_MINUTES = 120;
    private static final int TOTAL_LAYERS = 155;
    private static final List<String> JOBS = List.of("obudowa_rpi5", "brelok_logo_x24");

    private final Clock clock;

    public SimulatedPrinterConnector(Clock clock) {
        this.clock = clock;
    }

    @Override
    public boolean supports(ConnectionType type) {
        return type == ConnectionType.SIMULATED;
    }

    @Override
    public PrinterSnapshot fetchSnapshot(Printer printer) {
        Instant now = clock.instant();
        long seed = printer.getId() == null ? 0 : printer.getId();
        List<AmsSlot> slots = amsSlots(seed);
        if (seed % 3 == 2) {
            return new PrinterSnapshot(PrinterState.IDLE, null, 0, 0, 0, 0, 28.0, 25.0, slots, now);
        }
        int minute = (int) ((now.getEpochSecond() / 60 + seed * 37) % CYCLE_MINUTES);
        int progress = minute * 100 / CYCLE_MINUTES;
        return new PrinterSnapshot(
                PrinterState.RUNNING,
                JOBS.get((int) (seed % JOBS.size())),
                progress,
                TOTAL_LAYERS * progress / 100,
                TOTAL_LAYERS,
                CYCLE_MINUTES - minute,
                250.0,
                80.0,
                slots,
                now);
    }

    private static List<AmsSlot> amsSlots(long seed) {
        int activeTray = (int) (seed % 4);
        return List.of(
                new AmsSlot(0, 0, "PETG", "0A2CA5FF", 22, activeTray == 0),
                new AmsSlot(0, 1, "PLA", "000000FF", AmsSlot.UNKNOWN_REMAIN, activeTray == 1),
                new AmsSlot(0, 2, "PETG", "E2550FFF", 51, activeTray == 2),
                new AmsSlot(0, 3, "PLA", "F2F2F2FF", AmsSlot.UNKNOWN_REMAIN, activeTray == 3));
    }
}
