package pl.warstwa.api.domain.discount;

import pl.warstwa.api.domain.common.InvalidOperationException;

/** Kodu nie można użyć w tym zamówieniu. Komunikat jest dla klienta. */
public class DiscountRejectedException extends InvalidOperationException {

    public DiscountRejectedException(String message) {
        super(message);
    }
}
