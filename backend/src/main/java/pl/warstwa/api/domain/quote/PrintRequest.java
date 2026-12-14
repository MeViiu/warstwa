package pl.warstwa.api.domain.quote;

import jakarta.persistence.CascadeType;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.MapKeyColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import pl.warstwa.api.domain.common.BaseEntity;
import pl.warstwa.api.domain.common.CustomerLanguage;
import pl.warstwa.api.domain.common.InvalidOperationException;
import pl.warstwa.api.domain.payment.RefundRule;
import pl.warstwa.api.domain.payment.Refundable;
import pl.warstwa.api.domain.inventory.FilamentMaterial;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Zlecenie druku z pliku klienta. Zaczyna jako szkic z wyceną (klient może zmieniać opcje),
 * a po zamówieniu dostaje numer i kod do śledzenia.
 */
@Entity
@Table(name = "print_requests", schema = "sprzedaz")
public class PrintRequest extends BaseEntity implements Refundable {

    @Column(unique = true, length = 20)
    private String number;

    /** Klucz szkicu znany tylko serwerowi sklepu; bez niego nie da się zmienić ani zamówić wyceny. */
    @Column(nullable = false, length = 64)
    private String draftToken;

    /** Kod, który klient podaje razem z numerem, żeby sprawdzić status. */
    @Column(length = 12)
    private String trackingCode;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private PrintRequestStatus status = PrintRequestStatus.DRAFT;

    @Column(nullable = false, length = 120)
    private String fileName;

    @OneToOne(fetch = FetchType.LAZY, optional = false, cascade = CascadeType.ALL, orphanRemoval = true)
    @JoinColumn(name = "model_file_id", nullable = false)
    private ModelFile modelFile;

    /** Wymiary tego, co wyceniamy: całego pliku albo wybranej płyty. */
    @Embedded
    private ModelGeometry geometry;

    /** Płyty projektu Bambu Studio; pusta lista dla STL i 3MF bez płyt. */
    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "print_request_plates", schema = "sprzedaz",
            joinColumns = @JoinColumn(name = "print_request_id"))
    private List<ModelPlate> plates = new ArrayList<>();

    /** Płyta wybrana przez klienta; NULL to wszystkie płyty (albo plik bez płyt). */
    private Integer plate;

    /** Podglądy płyt (PNG); wczytywane tylko na żądanie, żeby lista zleceń nie pobierała obrazków. */
    @ElementCollection(fetch = FetchType.LAZY)
    @CollectionTable(name = "print_request_plate_thumbnails", schema = "sprzedaz",
            joinColumns = @JoinColumn(name = "print_request_id"))
    @MapKeyColumn(name = "plate_number")
    @Column(name = "png", columnDefinition = "bytea")
    private Map<Integer, byte[]> plateThumbnails = new HashMap<>();

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private FilamentMaterial material;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private PrintQuality quality;

    @Column(nullable = false)
    private int infillPercent;

    @Column(nullable = false)
    private int quantity;

    @Column(length = 40)
    private String color;

    /** Skala w procentach; NULL w zleceniach sprzed jej dodania oznacza 100%. */
    private Integer scalePercent;

    @Embedded
    private PrintQuote quote;

    @Column(length = 120)
    private String customerName;
    @Column(length = 160)
    private String customerEmail;
    @Column(length = 20)
    private String customerPhone;
    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    private ShippingMethod shippingMethod;
    @Column(length = 10)
    private String lockerCode;
    @Column(length = 200)
    private String address;
    @Column(length = 1000)
    private String notes;
    /** Język maili do klienta; NULL w starszych zleceniach oznacza polski. */
    @Enumerated(EnumType.STRING)
    @Column(length = 2)
    private CustomerLanguage language;
    @Column(precision = 10, scale = 2)
    private BigDecimal shippingPrice;
    @Column(length = 30)
    private String discountCode;
    @Column(precision = 10, scale = 2)
    private BigDecimal discountAmount;

    private Instant orderedAt;
    private Instant statusChangedAt;
    @Column(length = 60)
    private String statusChangedBy;
    /** Kiedy klient zapłacił online; NULL, gdy jeszcze nie zapłacił. */
    private Instant paidAt;

    /** Suma zwrotów dla klienta; null, gdy nic nie zwrócono. */
    @Column(precision = 10, scale = 2)
    private BigDecimal refundedAmount;

    /** Notatka pracowni dla klienta, np. powód odrzucenia. */
    @Column(length = 500)
    private String staffNote;

    protected PrintRequest() {
    }

    public PrintRequest(String draftToken, String fileName, byte[] model, ModelGeometry geometry,
                        QuoteOptions options, PrintQuote quote) {
        this(draftToken, fileName, model, ModelAnalysis.single(geometry), null, options, quote);
    }

    /**
     * Szkic z pliku, którego zawartość już odczytano.
     *
     * @param chosenPlate płyta do wyceny albo {@code null} dla wszystkich
     * @param quote       wycena geometrii {@link ModelAnalysis#geometryFor(Integer) tej płyty}
     */
    public PrintRequest(String draftToken, String fileName, byte[] model, ModelAnalysis analysis, Integer chosenPlate,
                        QuoteOptions options, PrintQuote quote) {
        this.draftToken = draftToken;
        this.fileName = safeFileName(fileName);
        this.modelFile = new ModelFile(model);
        this.plates = new ArrayList<>(analysis.plates());
        this.plateThumbnails = new HashMap<>(analysis.thumbnails());
        this.geometry = analysis.geometryFor(chosenPlate);
        this.plate = chosenPlate;
        applyOptions(options, quote);
    }

    /** Nowa wycena po zmianie materiału, jakości, wypełnienia albo liczby sztuk. */
    public void requote(QuoteOptions options, PrintQuote newQuote) {
        requireDraft();
        applyOptions(options, newQuote);
    }

    /**
     * Klient wybiera płytę (albo wszystkie: {@code null}). Potem trzeba przeliczyć wycenę,
     * bo zmieniają się objętość i wymiary.
     */
    public void choosePlate(Integer chosenPlate) {
        requireDraft();
        if (chosenPlate != null && plates.isEmpty()) {
            throw new InvalidOperationException("Ten plik nie ma płyt do wyboru");
        }
        geometry = ModelAnalysis.geometryFor(plates, geometry, chosenPlate);
        plate = chosenPlate;
    }

    public void order(String newNumber, String newTrackingCode, CustomerDetails customer, BigDecimal shipping,
                      Clock clock) {
        order(newNumber, newTrackingCode, customer, shipping, null, null, clock);
    }

    /** Zamówienie z kodem rabatowym; rabat odejmowany jest od ceny wydruku, nie od dostawy. */
    public void order(String newNumber, String newTrackingCode, CustomerDetails customer, BigDecimal shipping,
                      String code, BigDecimal discount, Clock clock) {
        requireDraft();
        if (discount != null && (discount.signum() < 0 || discount.compareTo(quote.price()) > 0)) {
            throw new InvalidOperationException("Rabat nie może przekraczać ceny wydruku");
        }
        discountCode = code;
        discountAmount = discount;
        number = newNumber;
        trackingCode = newTrackingCode;
        customerName = customer.name();
        customerEmail = customer.email();
        customerPhone = customer.phone();
        shippingMethod = customer.shippingMethod();
        lockerCode = customer.lockerCode();
        address = customer.address();
        notes = customer.notes();
        language = customer.language();
        shippingPrice = shipping;
        orderedAt = Instant.now(clock);
        moveTo(PrintRequestStatus.NEW, "klient", clock);
    }

    public void changeStatus(PrintRequestStatus next, String changedBy, String note, Clock clock) {
        if (status == PrintRequestStatus.DRAFT) {
            throw new InvalidOperationException("Ta wycena nie została jeszcze zamówiona");
        }
        if (next == PrintRequestStatus.REJECTED && (note == null || note.isBlank())) {
            throw new InvalidOperationException("Podaj klientowi powód odrzucenia zlecenia");
        }
        moveTo(next, changedBy, clock);
        if (note != null && !note.isBlank()) {
            staffNote = note.trim();
        }
    }

    /** Płacić można po potwierdzeniu przez pracownię, aż do wysyłki, i tylko raz. */
    public boolean canBePaid() {
        return !isPaid() && (status == PrintRequestStatus.ACCEPTED || status == PrintRequestStatus.PRINTING);
    }

    public void markPaid(Clock clock) {
        if (paidAt == null) {
            paidAt = Instant.now(clock);
        }
    }

    public boolean isPaid() {
        return paidAt != null;
    }

    @Override
    public BigDecimal refundable() {
        return isPaid() ? RefundRule.remaining(total(), refundedAmount) : BigDecimal.ZERO;
    }

    @Override
    public void recordRefund(BigDecimal amount) {
        if (!isPaid()) {
            throw new InvalidOperationException("Zlecenie nie zostało opłacone, więc nie ma czego zwracać");
        }
        refundedAmount = RefundRule.add(total(), refundedAmount, amount);
    }

    @Override
    public boolean canBeCancelled() {
        return status.canTransitionTo(PrintRequestStatus.CANCELLED);
    }

    @Override
    public void cancel(String changedBy, String reason, Clock clock) {
        changeStatus(PrintRequestStatus.CANCELLED, changedBy, reason, clock);
    }

    @Override
    public BigDecimal getRefundedAmount() {
        return refundedAmount == null ? BigDecimal.ZERO : refundedAmount;
    }

    public Instant getPaidAt() {
        return paidAt;
    }

    public boolean isDraft() {
        return status == PrintRequestStatus.DRAFT;
    }

    /** Do zapłaty: wydruk minus rabat plus dostawa. */
    public BigDecimal total() {
        BigDecimal goods = discountAmount == null ? quote.price() : quote.price().subtract(discountAmount);
        return shippingPrice == null ? goods : goods.add(shippingPrice);
    }

    @Override
    public String getDiscountCode() {
        return discountCode;
    }

    public BigDecimal getDiscountAmount() {
        return discountAmount;
    }

    public QuoteOptions options() {
        return new QuoteOptions(material, quality, infillPercent, quantity, color,
                scalePercent == null ? 100 : scalePercent);
    }

    private void moveTo(PrintRequestStatus next, String changedBy, Clock clock) {
        if (!status.canTransitionTo(next)) {
            throw new InvalidOperationException("Nie można zmienić statusu zlecenia z " + status + " na " + next);
        }
        status = next;
        statusChangedAt = Instant.now(clock);
        statusChangedBy = changedBy;
    }

    private void applyOptions(QuoteOptions options, PrintQuote newQuote) {
        material = options.material();
        quality = options.quality();
        infillPercent = options.infillPercent();
        quantity = options.quantity();
        color = options.color();
        scalePercent = options.scalePercent();
        quote = newQuote;
    }

    private void requireDraft() {
        if (!isDraft()) {
            throw new InvalidOperationException("Zlecenie zostało już zamówione i nie można zmienić wyceny");
        }
    }

    /** Nazwa pliku tylko do wyświetlenia: bez ścieżki i znaków sterujących. */
    static String safeFileName(String name) {
        String base = name == null ? "" : name.replace('\\', '/');
        base = base.substring(base.lastIndexOf('/') + 1).replaceAll("[^\\p{L}\\p{N} ._()-]", "_").trim();
        if (base.isEmpty()) {
            base = "model.stl";
        }
        return base.length() > 120 ? base.substring(base.length() - 120) : base;
    }

    @Override
    public String getNumber() {
        return number;
    }

    public String getDraftToken() {
        return draftToken;
    }

    public String getTrackingCode() {
        return trackingCode;
    }

    public PrintRequestStatus getStatus() {
        return status;
    }

    public String getFileName() {
        return fileName;
    }

    public byte[] getModel() {
        return modelFile.getContent();
    }

    public ModelGeometry getGeometry() {
        return geometry;
    }

    public List<ModelPlate> getPlates() {
        return plates.stream().sorted(Comparator.comparingInt(ModelPlate::plateNumber)).toList();
    }

    public Integer getPlate() {
        return plate;
    }

    /** Podgląd płyty z projektu (PNG przygotowany przez serwer), jeśli plik go miał. */
    public java.util.Optional<byte[]> plateThumbnail(int plateNumber) {
        return java.util.Optional.ofNullable(plateThumbnails.get(plateNumber)).map(byte[]::clone);
    }

    /** Wybrana płyta z nazwą; pusty, gdy wyceniamy cały plik. */
    public java.util.Optional<ModelPlate> chosenPlate() {
        return plate == null ? java.util.Optional.empty()
                : plates.stream().filter(p -> p.plateNumber() == plate).findFirst();
    }

    public PrintQuote getQuote() {
        return quote;
    }

    @Override
    public String getCustomerName() {
        return customerName;
    }

    @Override
    public String getCustomerEmail() {
        return customerEmail;
    }

    public String getCustomerPhone() {
        return customerPhone;
    }

    public ShippingMethod getShippingMethod() {
        return shippingMethod;
    }

    public String getLockerCode() {
        return lockerCode;
    }

    public String getAddress() {
        return address;
    }

    public String getNotes() {
        return notes;
    }

    @Override
    public CustomerLanguage getLanguage() {
        return CustomerLanguage.orDefault(language);
    }

    public BigDecimal getShippingPrice() {
        return shippingPrice;
    }

    public Instant getOrderedAt() {
        return orderedAt;
    }

    public Instant getStatusChangedAt() {
        return statusChangedAt;
    }

    public String getStatusChangedBy() {
        return statusChangedBy;
    }

    public String getStaffNote() {
        return staffNote;
    }
}
