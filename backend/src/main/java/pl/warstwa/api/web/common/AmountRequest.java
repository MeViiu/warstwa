package pl.warstwa.api.web.common;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

import java.math.BigDecimal;

public record AmountRequest(@NotNull @PositiveOrZero BigDecimal amount) {
}
