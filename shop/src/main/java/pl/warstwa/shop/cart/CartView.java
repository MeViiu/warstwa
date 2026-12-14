package pl.warstwa.shop.cart;

import pl.warstwa.shop.catalog.CatalogProduct;

import java.math.BigDecimal;
import java.util.List;

/**
 * Koszyk z aktualnymi cenami z serwera.
 *
 * @param changed         true, gdy coś zniknęło z koszyka albo ilość zmniejszono do stanu magazynu
 */
public record CartView(List<Line> lines, boolean changed) {

    public BigDecimal subtotal() {
        return lines.stream().map(Line::lineTotal).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public BigDecimal total() {
        return subtotal();
    }

    public boolean isEmpty() {
        return lines.isEmpty();
    }

    /** {@code personalization}: napis klienta na tej pozycji, null bez personalizacji. */
    public record Line(CatalogProduct product, String personalization, int quantity) {

        /** Cena sztuki; z napisem doliczamy dopłatę (tak samo liczy serwer). */
        public BigDecimal unitPrice() {
            return personalization == null || product.personalization() == null ? product.price()
                    : product.price().add(product.personalization().surcharge());
        }

        public BigDecimal lineTotal() {
            return unitPrice().multiply(BigDecimal.valueOf(quantity));
        }

        public int maxQuantity() {
            return product.maxOrderQuantity();
        }
    }
}
