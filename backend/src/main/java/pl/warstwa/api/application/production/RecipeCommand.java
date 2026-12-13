package pl.warstwa.api.application.production;

import java.math.BigDecimal;
import java.util.List;

public record RecipeCommand(Long productId, List<Line> lines) {

    public record Line(Long materialId, BigDecimal amountPerUnit) {
    }
}
