package pl.warstwa.api.domain.purchase;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import pl.warstwa.api.domain.common.InvalidOperationException;
import pl.warstwa.api.domain.common.SoftDeletableEntity;
import pl.warstwa.api.domain.inventory.ProductionMaterial;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Zamówienie materiałów u dostawcy. Przyjęcie dostawy (RECEIVED) zwiększa stan magazynu
 * produkcyjnego o zamówione ilości; dopiero wtedy materiał jest dostępny dla produkcji.
 */
@Entity
@Table(name = "purchase_orders", schema = "produkcja")
public class PurchaseOrder extends SoftDeletableEntity {

    @Column(nullable = false, unique = true, length = 20)
    private String number;

    @ManyToOne(optional = false, fetch = FetchType.EAGER)
    @JoinColumn(name = "supplier_id")
    private Supplier supplier;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private PurchaseOrderStatus status = PurchaseOrderStatus.DRAFT;

    @OneToMany(mappedBy = "purchaseOrder", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    private List<PurchaseOrderLine> lines = new ArrayList<>();

    private Instant orderedAt;

    private Instant receivedAt;

    @Column(length = 60)
    private String receivedBy;

    protected PurchaseOrder() {
    }

    public PurchaseOrder(String number, Supplier supplier) {
        if (supplier == null) {
            throw new InvalidOperationException("Zamówienie musi mieć dostawcę");
        }
        this.number = number;
        this.supplier = supplier;
    }

    public void addLine(ProductionMaterial material, BigDecimal quantity, BigDecimal unitPrice) {
        if (status != PurchaseOrderStatus.DRAFT) {
            throw new InvalidOperationException("Pozycje można zmieniać tylko w szkicu zamówienia");
        }
        if (quantity == null || quantity.signum() <= 0) {
            throw new InvalidOperationException("Ilość musi być większa od zera");
        }
        if (!material.unit().allowsFractions() && quantity.stripTrailingZeros().scale() > 0) {
            throw new InvalidOperationException(material.getName() + " zamawiamy w całych sztukach");
        }
        if (unitPrice != null && unitPrice.signum() < 0) {
            throw new InvalidOperationException("Cena nie może być ujemna");
        }
        boolean duplicate = lines.stream().anyMatch(line -> line.getMaterial().equals(material));
        if (duplicate) {
            throw new InvalidOperationException("Materiał " + material.getName() + " jest już w zamówieniu");
        }
        lines.add(new PurchaseOrderLine(this, material, quantity, unitPrice));
    }

    public void markOrdered(Clock clock) {
        if (lines.isEmpty()) {
            throw new InvalidOperationException("Nie można zamówić pustego zamówienia");
        }
        moveTo(PurchaseOrderStatus.ORDERED);
        orderedAt = Instant.now(clock);
    }

    /** Przyjęcie dostawy: każda pozycja zwiększa stan swojego materiału. */
    public void receive(Clock clock, String receivedByUser) {
        moveTo(PurchaseOrderStatus.RECEIVED);
        lines.forEach(PurchaseOrderLine::deliver);
        receivedAt = Instant.now(clock);
        receivedBy = receivedByUser;
    }

    public void cancel() {
        moveTo(PurchaseOrderStatus.CANCELLED);
    }

    private void moveTo(PurchaseOrderStatus next) {
        if (!status.canTransitionTo(next)) {
            throw new InvalidOperationException("Nie można zmienić statusu z " + status + " na " + next);
        }
        status = next;
    }

    public BigDecimal total() {
        return lines.stream().map(PurchaseOrderLine::lineTotal).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public String getNumber() {
        return number;
    }

    public Supplier getSupplier() {
        return supplier;
    }

    public PurchaseOrderStatus getStatus() {
        return status;
    }

    public List<PurchaseOrderLine> getLines() {
        return Collections.unmodifiableList(lines);
    }

    public Instant getOrderedAt() {
        return orderedAt;
    }

    public Instant getReceivedAt() {
        return receivedAt;
    }

    public String getReceivedBy() {
        return receivedBy;
    }
}
