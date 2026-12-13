package pl.warstwa.api.application.order;

import java.util.List;

public record OrderCommand(String customerName, String customerEmail, List<Line> lines) {

    public record Line(Long productId, int quantity) {
    }
}
