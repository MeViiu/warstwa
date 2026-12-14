package pl.warstwa.api.application.payment;

import pl.warstwa.api.domain.common.InvalidOperationException;

/** Nie skonfigurowano żadnego operatora płatności. */
public class PaymentsDisabledException extends InvalidOperationException {

    public PaymentsDisabledException() {
        super("Płatności online są wyłączone. Skontaktujemy się w sprawie płatności.");
    }
}
