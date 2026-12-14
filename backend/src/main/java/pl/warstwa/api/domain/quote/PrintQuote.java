package pl.warstwa.api.domain.quote;

import jakarta.persistence.Embeddable;

import java.math.BigDecimal;

/**
 * Rozbicie ceny wydruku, pokazywane klientowi i zapisywane przy zleceniu.
 * Koszty materiału, prądu i maszyny są za wszystkie sztuki razem; robocizna jest za całe zlecenie.
 *
 * @param gramsPerPiece szacowane zużycie filamentu na sztukę (z naddatkiem)
 * @param hoursPerPiece szacowany czas druku jednej sztuki
 * @param price         cena towaru brutto, bez dostawy
 * @param readyInDays   za ile dni roboczych wydruki będą gotowe do wysyłki (sprawdzenie modelu + druk)
 */
@Embeddable
public record PrintQuote(BigDecimal gramsPerPiece,
                         BigDecimal hoursPerPiece,
                         BigDecimal materialCost,
                         BigDecimal energyCost,
                         BigDecimal machineCost,
                         BigDecimal labourCost,
                         BigDecimal margin,
                         boolean minimumApplied,
                         BigDecimal price,
                         BigDecimal unitPrice,
                         Integer readyInDays) {
}
