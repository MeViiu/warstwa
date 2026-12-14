package pl.warstwa.shop.cart;

import pl.warstwa.shop.catalog.CatalogProduct;
import pl.warstwa.shop.catalog.Discount;

import java.math.BigDecimal;
import java.util.List;

/**
 * Koszyk z aktualnymi cenami z serwera.
 *
 * @param changed         true, gdy coś zniknęło z koszyka albo ilość zmniejszono do stanu magazynu
 * @param discount        rabat z kodu, policzony przez serwer (null = bez kodu)
 * @param discountProblem powód, dla którego wpisany kod przestał działać (null = brak problemu)
 */
public record CartView(List<Line> lines, boolean changed, Discount discount, String discountProblem) {

    public CartView(List<Line> lines, boolean changed) {
        this(lines, changed, null, null);
    }

    public BigDecimal subtotal() {
        return lines.stream().map(Line::lineTotal).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public BigDecimal total() {
        return discount == null ? subtotal() : subtotal().subtract(discount.amount());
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
