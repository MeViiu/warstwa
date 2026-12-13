package pl.warstwa.api.application.printer;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import pl.warstwa.api.domain.common.InvalidOperationException;
import pl.warstwa.api.domain.inventory.Filament;
import pl.warstwa.api.domain.inventory.FilamentMaterial;
import pl.warstwa.api.domain.printer.AmsSlot;
import pl.warstwa.api.domain.printer.ConnectionType;
import pl.warstwa.api.domain.printer.FilamentMatcher;
import pl.warstwa.api.domain.printer.Printer;
import pl.warstwa.api.domain.printer.PrinterConnector;
import pl.warstwa.api.domain.printer.PrinterSnapshot;
import pl.warstwa.api.domain.printer.PrinterState;
import pl.warstwa.api.infrastructure.persistence.FilamentRepository;
import pl.warstwa.api.infrastructure.persistence.PrinterRepository;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PrinterServiceTest {

    @Mock
    private PrinterRepository repository;
    @Mock
    private FilamentRepository filaments;
    @Mock
    private PrinterConnector connector;

    private PrinterService service() {
        return new PrinterService(repository, filaments, new PrinterConnectorRegistry(List.of(connector)),
                new FilamentMatcher(), Clock.systemUTC());
    }

    @Test
    void createSavesSimulatedPrinter() {
        when(repository.save(any(Printer.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Printer printer = service().create(new PrinterCommand("P-04", "X1 Carbon", ConnectionType.SIMULATED, null, null, null));

        assertThat(printer.getName()).isEqualTo("P-04");
        assertThat(printer.hasAccessCode()).isFalse();
    }

    @Test
    void createRejectsLanPrinterWithoutConnectionData() {
        assertThatThrownBy(() -> service().create(new PrinterCommand("P-01", "P1S", ConnectionType.BAMBU_LAN, null, null, null)))
                .isInstanceOf(InvalidOperationException.class);
    }

    @Test
    void updateWithoutCodeKeepsStoredOne() {
        Printer printer = new Printer("P-01", "P1S", ConnectionType.BAMBU_LAN);
        printer.configureConnection(ConnectionType.BAMBU_LAN, "192.168.30.11", "01P", "87654321");
        when(repository.findByIdAndDeletedAtIsNull(1L)).thenReturn(Optional.of(printer));

        service().update(1L, new PrinterCommand("P-01b", "P1S", ConnectionType.BAMBU_LAN, "192.168.30.12", "01P", " "));

        assertThat(printer.getName()).isEqualTo("P-01b");
        assertThat(printer.getHost()).isEqualTo("192.168.30.12");
        assertThat(printer.getAccessCode().value()).isEqualTo("87654321");
    }

    @Test
    void updateWithNewCodeReplacesIt() {
        Printer printer = new Printer("P-01", "P1S", ConnectionType.BAMBU_LAN);
        printer.configureConnection(ConnectionType.BAMBU_LAN, "192.168.30.11", "01P", "87654321");
        when(repository.findByIdAndDeletedAtIsNull(1L)).thenReturn(Optional.of(printer));

        service().update(1L, new PrinterCommand("P-01", "P1S", ConnectionType.BAMBU_LAN, "192.168.30.11", "01P", "11112222"));

        assertThat(printer.getAccessCode().value()).isEqualTo("11112222");
    }

    @Test
    void statusMatchesAmsSlotsWithStock() {
        Printer printer = new Printer("P-04", "X1", ConnectionType.SIMULATED);
        Filament blue = new Filament("PETG niebieski", FilamentMaterial.PETG, "#0A2CA5", new BigDecimal("220"),
                new BigDecimal("300"), null);
        PrinterSnapshot snapshot = new PrinterSnapshot(PrinterState.RUNNING, "zadanie", 10, 1, 10, 30, 250, 80,
                List.of(new AmsSlot(0, 0, "PETG", "0A2CA5FF", AmsSlot.UNKNOWN_REMAIN, true),
                        new AmsSlot(0, 1, "", "", AmsSlot.UNKNOWN_REMAIN, false)), Instant.now());
        when(repository.findByIdAndDeletedAtIsNull(1L)).thenReturn(Optional.of(printer));
        when(filaments.findAllByDeletedAtIsNull()).thenReturn(List.of(blue));
        when(connector.supports(ConnectionType.SIMULATED)).thenReturn(true);
        when(connector.fetchSnapshot(printer)).thenReturn(snapshot);

        PrinterStatus status = service().status(1L);

        assertThat(status.slots()).hasSize(2);
        assertThat(status.slots().get(0).filament()).isSameAs(blue);
        assertThat(status.slots().get(1).filament()).isNull();
    }

    @Test
    void statusOfAllCoversEveryActivePrinter() {
        Printer printer = new Printer("P-04", "X1", ConnectionType.SIMULATED);
        when(repository.findAllByDeletedAtIsNullOrderByIdAsc()).thenReturn(List.of(printer, printer));
        when(filaments.findAllByDeletedAtIsNull()).thenReturn(List.of());
        when(connector.supports(ConnectionType.SIMULATED)).thenReturn(true);
        when(connector.fetchSnapshot(printer)).thenReturn(PrinterSnapshot.offline(Instant.now()));

        assertThat(service().statusOfAll()).hasSize(2);
    }

    @Test
    void registryFailsForUnsupportedConnectionType() {
        PrinterConnectorRegistry registry = new PrinterConnectorRegistry(List.of(connector));
        when(connector.supports(ConnectionType.BAMBU_LAN)).thenReturn(false);

        assertThatThrownBy(() -> registry.connectorFor(ConnectionType.BAMBU_LAN))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Brak obsługi połączenia BAMBU_LAN");
    }
}
