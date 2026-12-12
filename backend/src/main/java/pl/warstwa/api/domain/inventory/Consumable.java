package pl.warstwa.api.domain.inventory;

import pl.warstwa.api.domain.common.StockUnit;

import java.math.BigDecimal;

/** Materiał zużywany w produkcji. */
public interface Consumable {

    void consume(BigDecimal amount);

    StockUnit unit();
}
