package pl.warstwa.api.domain.purchase;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import pl.warstwa.api.domain.common.BaseEntity;
import pl.warstwa.api.domain.inventory.ProductionMaterial;

import java.math.BigDecimal;

@Entity
@Table(name = "purchase_order_lines", schema = "produkcja")
public class PurchaseOrderLine extends BaseEntity {

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "purchase_order_id")
    private PurchaseOrder purchaseOrder;

    @ManyToOne(optional = false, fetch = FetchType.EAGER)
    @JoinColumn(name = "material_id")
    private ProductionMaterial material;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal quantity;

    /** Cena zakupu za jednostkę (g, szt.); opcjonalna, widoczna tylko dla kierownictwa. */
    @Column(precision = 10, scale = 4)
    private BigDecimal unitPrice;

    protected PurchaseOrderLine() {
    }

    PurchaseOrderLine(PurchaseOrder purchaseOrder, ProductionMaterial material, BigDecimal quantity, BigDecimal unitPrice) {
        this.purchaseOrder = purchaseOrder;
        this.material = material;
        this.quantity = quantity;
        this.unitPrice = unitPrice;
    }

    void deliver() {
        material.restock(quantity);
    }

    BigDecimal lineTotal() {
        return unitPrice == null ? BigDecimal.ZERO : unitPrice.multiply(quantity);
    }

    public ProductionMaterial getMaterial() {
        return material;
    }

    public BigDecimal getQuantity() {
        return quantity;
    }

    public BigDecimal getUnitPrice() {
        return unitPrice;
    }
}
