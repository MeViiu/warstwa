package pl.warstwa.api.application.printer;

import pl.warstwa.api.domain.printer.ConnectionType;

/** Przy edycji puste {@code accessCode} oznacza: zostaw zapisany kod. */
public record PrinterCommand(String name, String model, ConnectionType connectionType,
                             String host, String serialNumber, String accessCode) {
}
