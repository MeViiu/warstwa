package pl.warstwa.api.web.printer;

import pl.warstwa.api.application.printer.PrinterStatus;
import pl.warstwa.api.domain.inventory.Filament;
import pl.warstwa.api.domain.printer.AmsSlot;
import pl.warstwa.api.domain.printer.PrinterSnapshot;
import pl.warstwa.api.domain.printer.PrinterState;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record PrinterStatusResponse(
        PrinterResponse printer,
        PrinterState state,
        String jobName,
        int progressPercent,
        int layer,
        int totalLayers,
        int remainingMinutes,
        double nozzleTemperature,
        double bedTemperature,
        List<Slot> ams,
        Instant fetchedAt) {

    static final int LOW_AMS_PERCENT = 20;

    public static PrinterStatusResponse from(PrinterStatus status) {
        PrinterSnapshot snapshot = status.snapshot();
        return new PrinterStatusResponse(
                PrinterResponse.from(status.printer()),
                snapshot.state(),
                snapshot.jobName(),
                snapshot.progressPercent(),
                snapshot.layer(),
                snapshot.totalLayers(),
                snapshot.remainingMinutes(),
                snapshot.nozzleTemperature(),
                snapshot.bedTemperature(),
                status.slots().stream().map(Slot::from).toList(),
                snapshot.fetchedAt());
    }

    /**
     * @param remainPercent       z RFID drukarki, -1 gdy nieznane
     * @param stockFilamentGrams  stan dopasowanego filamentu w magazynie (null, gdy brak dopasowania)
     */
    public record Slot(int amsIndex, int trayIndex, String material, String colorHex, int remainPercent,
                       boolean active, boolean low, Long stockFilamentId, String stockFilamentName,
                       BigDecimal stockFilamentGrams) {

        static Slot from(PrinterStatus.MatchedSlot matched) {
            AmsSlot slot = matched.slot();
            Filament filament = matched.filament();
            return new Slot(slot.amsIndex(), slot.trayIndex(), slot.material(), slot.colorHex(), slot.remainPercent(),
                    slot.active(), slot.isLow(LOW_AMS_PERCENT),
                    filament == null ? null : filament.getId(),
                    filament == null ? null : filament.getName(),
                    filament == null ? null : filament.getQuantity());
        }
    }
}
