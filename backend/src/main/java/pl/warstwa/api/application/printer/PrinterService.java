package pl.warstwa.api.application.printer;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pl.warstwa.api.application.common.SoftDeleteCrudService;
import pl.warstwa.api.domain.inventory.Filament;
import pl.warstwa.api.domain.printer.FilamentMatcher;
import pl.warstwa.api.domain.printer.Printer;
import pl.warstwa.api.domain.printer.PrinterSnapshot;
import pl.warstwa.api.infrastructure.persistence.FilamentRepository;
import pl.warstwa.api.infrastructure.persistence.PrinterRepository;

import java.time.Clock;
import java.util.List;

@Service
public class PrinterService extends SoftDeleteCrudService<Printer> {

    private final PrinterRepository repository;
    private final FilamentRepository filamentRepository;
    private final PrinterConnectorRegistry connectors;
    private final FilamentMatcher matcher;

    public PrinterService(PrinterRepository repository, FilamentRepository filamentRepository,
                          PrinterConnectorRegistry connectors, FilamentMatcher matcher, Clock clock) {
        super(repository, clock, "Drukarka");
        this.repository = repository;
        this.filamentRepository = filamentRepository;
        this.connectors = connectors;
        this.matcher = matcher;
    }

    @Transactional
    public Printer create(PrinterCommand command) {
        Printer printer = new Printer(command.name(), command.model(), command.connectionType());
        printer.configureConnection(command.connectionType(), command.host(), command.serialNumber(), command.accessCode());
        return repository.save(printer);
    }

    @Transactional
    public Printer update(Long id, PrinterCommand command) {
        Printer printer = getActive(id);
        printer.rename(command.name(), command.model());
        boolean keepStoredCode = (command.accessCode() == null || command.accessCode().isBlank()) && printer.hasAccessCode();
        String accessCode = keepStoredCode ? printer.getAccessCode().value() : command.accessCode();
        printer.configureConnection(command.connectionType(), command.host(), command.serialNumber(), accessCode);
        return printer;
    }

    /** Bez transakcji: odczyt z drukarki może trwać kilka sekund i nie powinien blokować połączenia z bazą. */
    public PrinterStatus status(Long id) {
        return statusOf(getActive(id), filamentRepository.findAllByDeletedAtIsNull());
    }

    public List<PrinterStatus> statusOfAll() {
        List<Filament> filaments = filamentRepository.findAllByDeletedAtIsNull();
        return findActive().stream().map(printer -> statusOf(printer, filaments)).toList();
    }

    private PrinterStatus statusOf(Printer printer, List<Filament> filaments) {
        PrinterSnapshot snapshot = connectors.connectorFor(printer.getConnectionType()).fetchSnapshot(printer);
        List<PrinterStatus.MatchedSlot> slots = snapshot.amsSlots().stream()
                .map(slot -> new PrinterStatus.MatchedSlot(slot, matcher.match(slot, filaments).orElse(null)))
                .toList();
        return new PrinterStatus(printer, snapshot, slots);
    }
}
