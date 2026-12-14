package pl.warstwa.api.application.discount;

import java.math.BigDecimal;

/** Kod zastosowany do zamówienia: jaki i ile odjęto od wartości towaru. */
public record AppliedDiscount(String code, BigDecimal amount) {
}
