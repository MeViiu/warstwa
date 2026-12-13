package pl.warstwa.api.application.printer;

import org.springframework.stereotype.Component;
import pl.warstwa.api.domain.printer.ConnectionType;
import pl.warstwa.api.domain.printer.PrinterConnector;

import java.util.List;

/** Wybiera implementację {@link PrinterConnector} pasującą do typu połączenia drukarki. */
@Component
public class PrinterConnectorRegistry {

    private final List<PrinterConnector> connectors;

    public PrinterConnectorRegistry(List<PrinterConnector> connectors) {
        this.connectors = List.copyOf(connectors);
    }

    public PrinterConnector connectorFor(ConnectionType type) {
        return connectors.stream()
                .filter(connector -> connector.supports(type))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("Brak obsługi połączenia " + type));
    }
}
