package pl.warstwa.api.domain.printer;

import java.util.Locale;

public enum PrinterState {
    IDLE,
    PREPARING,
    RUNNING,
    PAUSED,
    FINISHED,
    FAILED,
    OFFLINE;

    /** Tłumaczy pole "gcode_state" z raportu Bambu Lab. */
    public static PrinterState fromBambuGcodeState(String gcodeState) {
        if (gcodeState == null) {
            return IDLE;
        }
        return switch (gcodeState.toUpperCase(Locale.ROOT)) {
            case "PREPARE", "SLICING" -> PREPARING;
            case "RUNNING" -> RUNNING;
            case "PAUSE" -> PAUSED;
            case "FINISH" -> FINISHED;
            case "FAILED" -> FAILED;
            default -> IDLE;
        };
    }
}
