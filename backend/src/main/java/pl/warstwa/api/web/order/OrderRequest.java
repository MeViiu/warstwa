package pl.warstwa.api.web.order;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import pl.warstwa.api.application.order.OrderCommand;
import pl.warstwa.api.domain.inventory.Personalization;

import java.util.List;

public record OrderRequest(
        @NotBlank @Size(max = 120) String customerName,
        @NotBlank @Email @Size(max = 160) String customerEmail,
        @NotEmpty List<@Valid Line> lines,
        @Size(max = 30) String discountCode) {

    public OrderCommand toCommand() {
        return new OrderCommand(customerName, customerEmail, lines.stream()
                .map(line -> new OrderCommand.Line(line.productId(), line.quantity(), line.personalization()))
                .toList(), discountCode, null);
    }

    public record Line(@NotNull Long productId, @Positive int quantity,
                       @Size(max = Personalization.MAX_TEXT) String personalization) {
    }
}
