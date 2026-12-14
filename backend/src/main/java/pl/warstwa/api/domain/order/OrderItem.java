package pl.warstwa.api.domain.order;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import pl.warstwa.api.domain.common.BaseEntity;
import pl.warstwa.api.domain.inventory.Personalization;
import pl.warstwa.api.domain.inventory.Product;

import java.math.BigDecimal;

@Entity
@Table(name = "order_items", schema = "sprzedaz")
public class OrderItem extends BaseEntity {

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "order_id")
    private CustomerOrder order;

    @ManyToOne(optional = false, fetch = FetchType.EAGER)
    @JoinColumn(name = "product_id")
    private Product product;

    @Column(nullable = false)
    private int quantity;

    /** Cena z chwili zamówienia (z dopłatą za napis), żeby późniejsza zmiana cennika nie zmieniała starych zamówień. */
    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal unitPrice;

    /** Napis klienta na tej pozycji, np. imię na breloku; null bez personalizacji. */
    @Column(length = Personalization.MAX_TEXT)
    private String personalization;

    protected OrderItem() {
    }

    OrderItem(CustomerOrder order, Product product, int quantity, String personalizationText) {
        this.order = order;
        this.product = product;
        this.quantity = quantity;
        this.personalization = product.personalization().accept(personalizationText);
        this.unitPrice = product.unitPrice(personalization);
    }

    BigDecimal lineTotal() {
        return unitPrice.multiply(BigDecimal.valueOf(quantity));
    }

    void returnToStock() {
        product.restock(BigDecimal.valueOf(quantity));
    }

    public Product getProduct() {
        return product;
    }

    public int getQuantity() {
        return quantity;
    }

    public String getPersonalization() {
        return personalization;
    }

    public BigDecimal getUnitPrice() {
        return unitPrice;
    }
}
