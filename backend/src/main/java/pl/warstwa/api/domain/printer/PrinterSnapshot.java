package pl.warstwa.api.domain.printer;

import java.time.Instant;
import java.util.List;

/** Stan drukarki w danej chwili: zadanie, postęp, temperatury i sloty AMS. */
public record PrinterSnapshot(
        PrinterState state,
        String jobName,
        int progressPercent,
        int layer,
        int totalLayers,
        int remainingMinutes,
        double nozzleTemperature,
        double bedTemperature,
        List<AmsSlot> amsSlots,
        Instant fetchedAt) {

    public PrinterSnapshot {
        amsSlots = List.copyOf(amsSlots);
    }

    public static PrinterSnapshot offline(Instant fetchedAt) {
        return new PrinterSnapshot(PrinterState.OFFLINE, null, 0, 0, 0, 0, 0, 0, List.of(), fetchedAt);
    }
}
