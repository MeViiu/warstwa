package pl.warstwa.api.domain.payment;

import pl.warstwa.api.domain.common.CustomerLanguage;

import java.math.BigDecimal;
import java.time.Clock;

/** Coś, za co klient zapłacił i co można (w części albo w całości) zwrócić: zamówienie albo zlecenie druku. */
public interface Refundable {

    String getNumber();

    String getCustomerName();

    String getCustomerEmail();

    CustomerLanguage getLanguage();

    /** Kod rabatowy użyty przy zamówieniu, null gdy go nie było. */
    String getDiscountCode();

    /** Ile jeszcze można zwrócić; zero, gdy nic nie zapłacono albo wszystko już zwrócono. */
    BigDecimal refundable();

    BigDecimal getRefundedAmount();

    void recordRefund(BigDecimal amount);

    boolean canBeCancelled();

    void cancel(String changedBy, String reason, Clock clock);
}
