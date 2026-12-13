package pl.warstwa.api.web.printer;

import pl.warstwa.api.domain.printer.ConnectionType;
import pl.warstwa.api.domain.printer.Printer;

import java.time.Instant;

/** Kod dostępu nigdy nie jest zwracany; widać tylko, czy jest zapisany. */
public record PrinterResponse(Long id, String name, String model, ConnectionType connectionType, String host,
                              String serialNumber, boolean accessCodeSet, Instant deletedAt) {

    public static PrinterResponse from(Printer printer) {
        return new PrinterResponse(printer.getId(), printer.getName(), printer.getModel(), printer.getConnectionType(),
                printer.getHost(), printer.getSerialNumber(), printer.hasAccessCode(), printer.getDeletedAt());
    }
}
