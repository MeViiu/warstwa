package pl.warstwa.api.web.printer;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import pl.warstwa.api.application.printer.PrinterCommand;
import pl.warstwa.api.domain.printer.ConnectionType;

public record PrinterRequest(
        @NotBlank @Size(max = 40) String name,
        @NotBlank @Size(max = 40) String model,
        @NotNull ConnectionType connectionType,
        @Size(max = 45) String host,
        @Size(max = 40) String serialNumber,
        @Size(max = 32) String accessCode) {

    public PrinterCommand toCommand() {
        return new PrinterCommand(name, model, connectionType, host, serialNumber, accessCode);
    }
}
