package pl.warstwa.api.application.quote;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pl.warstwa.api.application.discount.AppliedDiscount;
import pl.warstwa.api.application.discount.DiscountService;
import pl.warstwa.api.application.notification.CustomerNotifications;
import pl.warstwa.api.domain.common.InvalidOperationException;
import pl.warstwa.api.domain.common.NotFoundException;
import pl.warstwa.api.domain.discount.DiscountScope;
import pl.warstwa.api.domain.inventory.FilamentMaterial;
import pl.warstwa.api.domain.quote.CustomerDetails;
import pl.warstwa.api.domain.quote.ModelAnalysis;
import pl.warstwa.api.domain.quote.ModelGeometry;
import pl.warstwa.api.domain.quote.PricingValues;
import pl.warstwa.api.domain.quote.PrintRequest;
import pl.warstwa.api.domain.quote.PrintRequestStatus;
import pl.warstwa.api.domain.quote.QuoteCalculator;
import pl.warstwa.api.domain.quote.QuoteOptions;
import pl.warstwa.api.infrastructure.persistence.PrintRequestRepository;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Base64;
import java.math.BigDecimal;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Druk z pliku klienta: wycena (szkic), zmiana opcji, zamówienie, śledzenie przez klienta
 * i obsługa zleceń przez pracownię.
 */
@Service
public class PrintRequestService {

    static final Duration DRAFT_LIFETIME = Duration.ofHours(24);
    private static final String TRACKING_ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final int TRACKING_LENGTH = 8;
    private static final int TOKEN_BYTES = 32;
    private static final DateTimeFormatter NUMBER_MONTH =
            DateTimeFormatter.ofPattern("yyMM").withZone(ZoneId.of("Europe/Warsaw"));

    private final PrintRequestRepository repository;
    private final ModelAnalyzer analyzer;
    private final QuoteCalculator calculator;
    private final PricingService pricing;
    private final CustomerNotifications notifications;
    private final DiscountService discounts;
    private final Clock clock;
    private final SecureRandom random = new SecureRandom();

    public PrintRequestService(PrintRequestRepository repository, ModelAnalyzer analyzer, QuoteCalculator calculator,
                               PricingService pricing, CustomerNotifications notifications,
                               DiscountService discounts, Clock clock) {
        this.repository = repository;
        this.analyzer = analyzer;
        this.calculator = calculator;
        this.pricing = pricing;
        this.notifications = notifications;
        this.discounts = discounts;
        this.clock = clock;
    }

    /** Odczytuje model, wycenia go i zapisuje jako szkic. Plik, którego nie da się przeliczyć, nie trafia do bazy. */
    @Transactional
    public PrintRequest createDraft(String fileName, byte[] file, QuoteOptions options) {
        return createDraft(fileName, file, options, null);
    }

    /**
     * Jak wyżej, z wyborem płyty projektu Bambu Studio ({@code null}: wszystkie płyty).
     * Wycena dotyczy tylko wybranej płyty, ale pracownia dostaje cały plik projektu.
     */
    @Transactional
    public PrintRequest createDraft(String fileName, byte[] file, QuoteOptions options, Integer plate) {
        ModelAnalysis analysis = analyzer.analyze(file);
        ModelGeometry geometry = analysis.geometryFor(plate);
        PricingValues values = pricing.current();
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(randomBytes());
        return repository.save(new PrintRequest(token, fileName, file, analysis, plate, options,
                calculator.quote(geometry, options, values)));
    }

    @Transactional
    public PrintRequest requote(Long id, String token, QuoteOptions options) {
        PrintRequest draft = draft(id, token);
        return requote(draft, options, draft.getPlate());
    }

    /** Nowe opcje i (dla projektów z płytami) inna płyta. */
    @Transactional
    public PrintRequest requote(Long id, String token, QuoteOptions options, Integer plate) {
        return requote(draft(id, token), options, plate);
    }

    private PrintRequest requote(PrintRequest draft, QuoteOptions options, Integer plate) {
        draft.choosePlate(plate);
        draft.requote(options, calculator.quote(draft.getGeometry(), options, pricing.current()));
        return draft;
    }

    @Transactional
    public PrintRequest order(Long id, String token, CustomerDetails customer, String discountCode) {
        PrintRequest draft = draft(id, token);
        PricingValues values = pricing.current();
        Optional<AppliedDiscount> discount = discounts.redeem(discountCode, DiscountScope.PRINT, draft.getQuote().price());
        draft.order(nextNumber(), trackingCode(), customer,
                values.shippingPrice(customer.shippingMethod(), draft.getQuote().price()),
                discount.map(AppliedDiscount::code).orElse(null), discount.map(AppliedDiscount::amount).orElse(null),
                clock);
        notifications.printOrdered(draft);
        return draft;
    }

    /**
     * Cena tego samego modelu z każdego oferowanego materiału (pozostałe opcje bez zmian).
     * Materiał, którego model nie spełnia (np. za duży), jest pomijany.
     */
    @Transactional(readOnly = true)
    public Map<FilamentMaterial, BigDecimal> alternatives(PrintRequest request) {
        PricingValues values = pricing.current();
        QuoteOptions chosen = request.options();
        Map<FilamentMaterial, BigDecimal> prices = new EnumMap<>(FilamentMaterial.class);
        for (FilamentMaterial material : values.pricePerKg().keySet()) {
            QuoteOptions other = new QuoteOptions(material, chosen.quality(), chosen.infillPercent(), chosen.quantity(),
                    chosen.color(), chosen.scalePercent());
            try {
                prices.put(material, calculator.quote(request.getGeometry(), other, values).price());
            } catch (InvalidOperationException e) {
                // Tego materiału nie da się zaproponować dla tego modelu.
            }
        }
        return prices;
    }

    @Transactional(readOnly = true)
    public PrintRequest draft(Long id, String token) {
        PrintRequest request = repository.findById(id).filter(found -> matches(found.getDraftToken(), token))
                .orElseThrow(() -> new NotFoundException("Wycena", id));
        if (!request.isDraft()) {
            throw new NotFoundException("Wycena", id);
        }
        return request;
    }

    /** Status dla klienta: tylko z poprawnym numerem i kodem (ta sama odpowiedź dla obu błędów). */
    @Transactional(readOnly = true)
    public PrintRequest track(String number, String code) {
        String normalized = number == null ? "" : number.trim().toUpperCase();
        return repository.findByNumber(normalized)
                .filter(found -> matches(found.getTrackingCode(), code == null ? "" : code.trim().toUpperCase()))
                .orElseThrow(() -> new NotFoundException("Zlecenie", normalized));
    }

    @Transactional(readOnly = true)
    public List<PrintRequest> ordered() {
        return repository.findByStatusNotOrderByOrderedAtDesc(PrintRequestStatus.DRAFT);
    }

    @Transactional(readOnly = true)
    public PrintRequest get(Long id) {
        return repository.findById(id).filter(found -> !found.isDraft())
                .orElseThrow(() -> new NotFoundException("Zlecenie", id));
    }

    /** Podgląd płyty dla klienta, który ma klucz szkicu (sklep). */
    @Transactional(readOnly = true)
    public byte[] draftPlateThumbnail(Long id, String token, int plate) {
        return draft(id, token).plateThumbnail(plate)
                .orElseThrow(() -> new NotFoundException("Podgląd płyty", (long) plate));
    }

    /** Podgląd płyty zamówionego zlecenia dla pracowni. */
    @Transactional(readOnly = true)
    public byte[] plateThumbnail(Long id, int plate) {
        return get(id).plateThumbnail(plate).orElseThrow(() -> new NotFoundException("Podgląd płyty", (long) plate));
    }

    @Transactional(readOnly = true)
    public byte[] model(Long id) {
        return get(id).getModel();
    }

    @Transactional
    public PrintRequest changeStatus(Long id, PrintRequestStatus next, String changedBy, String note) {
        PrintRequest request = get(id);
        request.changeStatus(next, changedBy, note, clock);
        if (next == PrintRequestStatus.CANCELLED || next == PrintRequestStatus.REJECTED) {
            discounts.release(request.getDiscountCode());
        }
        notifications.printStatusChanged(request);
        return request;
    }

    @Transactional(readOnly = true)
    public long countAwaitingReview() {
        return repository.countByStatus(PrintRequestStatus.NEW);
    }

    /** Nikt nie zamówił wyceny w ciągu doby: plik klienta nie jest dłużej przechowywany. */
    @Scheduled(fixedDelayString = "PT1H", initialDelayString = "PT1M")
    @Transactional
    public void purgeAbandonedDrafts() {
        repository.deleteAll(repository.findByStatusAndCreatedAtBefore(PrintRequestStatus.DRAFT,
                clock.instant().minus(DRAFT_LIFETIME)));
    }

    private String nextNumber() {
        return "D-%s-%04d".formatted(NUMBER_MONTH.format(clock.instant()), repository.countByNumberIsNotNull() + 1);
    }

    private String trackingCode() {
        StringBuilder code = new StringBuilder(TRACKING_LENGTH);
        for (int i = 0; i < TRACKING_LENGTH; i++) {
            code.append(TRACKING_ALPHABET.charAt(random.nextInt(TRACKING_ALPHABET.length())));
        }
        return code.toString();
    }

    private byte[] randomBytes() {
        byte[] bytes = new byte[TOKEN_BYTES];
        random.nextBytes(bytes);
        return bytes;
    }

    private static boolean matches(String expected, String provided) {
        return expected != null && provided != null && MessageDigest.isEqual(
                expected.getBytes(StandardCharsets.UTF_8), provided.getBytes(StandardCharsets.UTF_8));
    }
}
