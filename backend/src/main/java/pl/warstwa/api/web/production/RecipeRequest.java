package pl.warstwa.api.web.production;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import pl.warstwa.api.application.production.RecipeCommand;

import java.math.BigDecimal;
import java.util.List;

public record RecipeRequest(@NotNull Long productId, @NotEmpty List<@Valid Line> lines) {

    public RecipeCommand toCommand() {
        return new RecipeCommand(productId, lines.stream()
                .map(line -> new RecipeCommand.Line(line.materialId(), line.amountPerUnit()))
                .toList());
    }

    public record Line(@NotNull Long materialId, @NotNull @Positive BigDecimal amountPerUnit) {
    }
}
