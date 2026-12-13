package pl.warstwa.api.domain.printer;

/** Sposób odczytu stanu drukarki. Każdy typ połączenia ma własną implementację. */
public interface PrinterConnector {

    boolean supports(ConnectionType type);

    PrinterSnapshot fetchSnapshot(Printer printer);
}
