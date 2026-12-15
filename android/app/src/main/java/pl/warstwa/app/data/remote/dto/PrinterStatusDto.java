package pl.warstwa.app.data.remote.dto;

import java.math.BigDecimal;
import java.util.List;

public record PrinterStatusDto(
        Printer printer,
        String state,
        String jobName,
        int progressPercent,
        int layer,
        int totalLayers,
        int remainingMinutes,
        int nozzleTemperature,
        int bedTemperature,
        List<Slot> ams
) {
    public record Printer(long id, String name, String model) {
    }

    public record Slot(
            String material,
            String colorHex,
            int remainPercent,
            BigDecimal stockFilamentGrams,
            boolean active,
            boolean low
    ) {
    }
}