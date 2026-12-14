package pl.warstwa.api.application.dashboard;

/** Sprawa wymagająca uwagi, pokazywana na pulpicie od najpilniejszej. */
public record Alert(Severity severity, Type type, String message) {

    public enum Severity {
        CRITICAL,
        WARNING,
        INFO
    }

    public enum Type {
        PRINTER_ERROR,
        PRINTER_OFFLINE,
        AMS_LOW,
        MATERIAL_LOW,
        NEW_ORDERS,
        DELIVERY_PENDING,
        PRINT_REQUESTS
    }
}
