package pl.warstwa.api.domain.order;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import pl.warstwa.api.domain.common.CustomerLanguage;
import pl.warstwa.api.domain.common.InvalidOperationException;
import pl.warstwa.api.domain.payment.RefundRule;
import pl.warstwa.api.domain.payment.Refundable;
import pl.warstwa.api.domain.common.SoftDeletableEntity;
import pl.warstwa.api.domain.inventory.Product;

import java.math.BigDecimal;
import java.time.Clock;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Zamówienie klienta. Pozycje od razu zdejmują towar z magazynu sprzedażowego, anulowanie go zwraca. */
@Entity
@Table(name = "customer_orders", schema = "sprzedaz")
public class CustomerOrder extends SoftDeletableEntity implements Refundable {

    @Column(nullable = false, unique = true, length = 20)
    private String number;

    @Column(nullable = false, length = 120)
    private String customerName;

    @Column(nullable = false, length = 160)
    private String customerEmail;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private OrderStatus status = OrderStatus.NEW;

    @OneToMany(mappedBy = "order", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    private List<OrderItem> items = new ArrayList<>();

    /** Kod rabatowy użyty przy zamówieniu (null = bez rabatu). */
    @Column(length = 30)
    private String discountCode;

    @Column(precision = 10, scale = 2)
    private BigDecimal discountAmount;

    /** Suma zwrotów dla klienta; null, gdy nic nie zwrócono. */
    @Column(precision = 10, scale = 2)
    private BigDecimal refundedAmount;

    /** Język maili do klienta; NULL w starszych zamówieniach oznacza polski. */
    @Enumerated(EnumType.STRING)
    @Column(length = 2)
    private CustomerLanguage language;

    /** Historia statusów; ładowana tylko na ekranie szczegółów, dlatego LAZY. */
    @OneToMany(mappedBy = "order", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id")
    private List<OrderStatusChange> history = new ArrayList<>();

    protected CustomerOrder() {
    }

    /** {@code createdBy}: login pracownika albo „sklep WWW” dla zamówień z internetu. */
    public CustomerOrder(String number, String customerName, String customerEmail, String createdBy) {
        if (customerName == null || customerName.isBlank()) {
            throw new InvalidOperationException("Nazwa klienta jest wymagana");
        }
        this.number = number;
        this.customerName = customerName.trim();
        this.customerEmail = customerEmail;
        history.add(new OrderStatusChange(this, null, status, createdBy));
    }

    public void addItem(Product product, int quantity) {
        addItem(product, quantity, null);
    }

    /** {@code personalization}: napis klienta (np. imię na breloku) albo null; sprawdza go produkt. */
    public void addItem(Product product, int quantity, String personalization) {
        if (status != OrderStatus.NEW) {
            throw new InvalidOperationException("Pozycje można dodawać tylko do nowego zamówienia");
        }
        if (quantity <= 0) {
            throw new InvalidOperationException("Ilość musi być większa od zera");
        }
        OrderItem item = new OrderItem(this, product, quantity, personalization);
        product.consume(BigDecimal.valueOf(quantity));
        items.add(item);
    }

    public void changeStatus(OrderStatus next, String changedBy) {
        if (!status.canTransitionTo(next)) {
            throw new InvalidOperationException("Nie można zmienić statusu z " + status + " na " + next);
        }
        if (next.releasesStock()) {
            items.forEach(OrderItem::returnToStock);
        }
        history.add(new OrderStatusChange(this, status, next, changedBy));
        status = next;
    }

    /** Wartość towaru przed rabatem. */
    public BigDecimal itemsTotal() {
        return items.stream().map(OrderItem::lineTotal).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    /** Rabat można dodać tylko do nowego zamówienia i nie większy niż wartość towaru. */
    public void applyDiscount(String code, BigDecimal amount) {
        if (status != OrderStatus.NEW) {
            throw new InvalidOperationException("Rabat można dodać tylko do nowego zamówienia");
        }
        if (amount == null || amount.signum() < 0 || amount.compareTo(itemsTotal()) > 0) {
            throw new InvalidOperationException("Rabat nie może przekraczać wartości towaru");
        }
        discountCode = code;
        discountAmount = amount;
    }

    /** Do zapłaty: wartość pozycji w cenach z chwili zamówienia minus rabat. */
    public BigDecimal total() {
        return discountAmount == null ? itemsTotal() : itemsTotal().subtract(discountAmount);
    }

    /** Opłacone, jeśli kiedykolwiek miało status PAID (także gdy potem je wysłano albo anulowano). */
    public boolean isPaid() {
        return history.stream().anyMatch(change -> change.getToStatus() == OrderStatus.PAID);
    }

    @Override
    public BigDecimal refundable() {
        return isPaid() ? RefundRule.remaining(total(), refundedAmount) : BigDecimal.ZERO;
    }

    @Override
    public void recordRefund(BigDecimal amount) {
        if (!isPaid()) {
            throw new InvalidOperationException("Zamówienie nie zostało opłacone, więc nie ma czego zwracać");
        }
        refundedAmount = RefundRule.add(total(), refundedAmount, amount);
    }

    @Override
    public BigDecimal getRefundedAmount() {
        return refundedAmount == null ? BigDecimal.ZERO : refundedAmount;
    }

    @Override
    public boolean canBeCancelled() {
        return status.canTransitionTo(OrderStatus.CANCELLED);
    }

    @Override
    public void cancel(String changedBy, String reason, Clock clock) {
        changeStatus(OrderStatus.CANCELLED, changedBy);
    }

    @Override
    public String getDiscountCode() {
        return discountCode;
    }

    public BigDecimal getDiscountAmount() {
        return discountAmount;
    }

    @Override
    public String getNumber() {
        return number;
    }

    public void useLanguage(CustomerLanguage newLanguage) {
        language = newLanguage;
    }

    @Override
    public CustomerLanguage getLanguage() {
        return CustomerLanguage.orDefault(language);
    }

    @Override
    public String getCustomerName() {
        return customerName;
    }

    @Override
    public String getCustomerEmail() {
        return customerEmail;
    }

    public OrderStatus getStatus() {
        return status;
    }

    public List<OrderItem> getItems() {
        return Collections.unmodifiableList(items);
    }

    public List<OrderStatusChange> getHistory() {
        return Collections.unmodifiableList(history);
    }
}
