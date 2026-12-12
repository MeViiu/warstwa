package pl.warstwa.api.domain.common;

import java.math.BigDecimal;

public class InsufficientStockException extends DomainException {

    public InsufficientStockException(String itemName, BigDecimal requested, BigDecimal available, StockUnit unit) {
        super("Za mało: %s (potrzeba %s %s, dostępne %s %s)".formatted(
                itemName,
                requested.stripTrailingZeros().toPlainString(), unit.symbol(),
                available.stripTrailingZeros().toPlainString(), unit.symbol()));
    }
}
