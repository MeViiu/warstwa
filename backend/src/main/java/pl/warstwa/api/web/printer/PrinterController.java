package pl.warstwa.api.web.printer;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import pl.warstwa.api.application.common.SoftDeleteCrudService;
import pl.warstwa.api.application.printer.PrinterService;
import pl.warstwa.api.domain.printer.Printer;
import pl.warstwa.api.infrastructure.security.Roles;
import pl.warstwa.api.web.common.TrashableController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/printers")
public class PrinterController extends TrashableController<Printer, PrinterResponse> {

    private final PrinterService service;

    public PrinterController(PrinterService service) {
        this.service = service;
    }

    @GetMapping
    @PreAuthorize(Roles.INVENTORY_READ)
    public List<PrinterResponse> list() {
        return service.findActive().stream().map(this::toResponse).toList();
    }

    /** Stan na żywo wszystkich drukarek: zadanie, postęp, temperatury i sloty AMS z dopasowaniem do magazynu. */
    @GetMapping("/status")
    @PreAuthorize(Roles.INVENTORY_READ)
    public List<PrinterStatusResponse> statusOfAll() {
        return service.statusOfAll().stream().map(PrinterStatusResponse::from).toList();
    }

    @GetMapping("/{id}/status")
    @PreAuthorize(Roles.INVENTORY_READ)
    public PrinterStatusResponse status(@PathVariable Long id) {
        return PrinterStatusResponse.from(service.status(id));
    }

    @PostMapping
    @PreAuthorize(Roles.OWNER)
    @ResponseStatus(HttpStatus.CREATED)
    public PrinterResponse create(@Valid @RequestBody PrinterRequest request) {
        return toResponse(service.create(request.toCommand()));
    }

    @PutMapping("/{id}")
    @PreAuthorize(Roles.OWNER)
    public PrinterResponse update(@PathVariable Long id, @Valid @RequestBody PrinterRequest request) {
        return toResponse(service.update(id, request.toCommand()));
    }

    @Override
    protected SoftDeleteCrudService<Printer> service() {
        return service;
    }

    @Override
    protected PrinterResponse toResponse(Printer printer) {
        return PrinterResponse.from(printer);
    }
}
