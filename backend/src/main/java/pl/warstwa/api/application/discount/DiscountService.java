package pl.warstwa.api.application.discount;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pl.warstwa.api.application.common.SoftDeleteCrudService;
import pl.warstwa.api.domain.common.InvalidOperationException;
import pl.warstwa.api.domain.discount.DiscountCode;
import pl.warstwa.api.domain.discount.DiscountRejectedException;
import pl.warstwa.api.domain.discount.DiscountScope;
import pl.warstwa.api.domain.discount.DiscountTerms;
import pl.warstwa.api.infrastructure.persistence.DiscountCodeRepository;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Locale;
import java.util.Optional;

/** Kody rabatowe: zarządzanie (kierownictwo), podgląd rabatu dla klienta i użycie przy zamówieniu. */
@Service
public class DiscountService extends SoftDeleteCrudService<DiscountCode> {

    private static final ZoneId SHOP_ZONE = ZoneId.of("Europe/Warsaw");

    private final DiscountCodeRepository repository;
    private final Clock clock;

    public DiscountService(DiscountCodeRepository repository, Clock clock) {
        super(repository, clock, "Kod rabatowy");
        this.repository = repository;
        this.clock = clock;
    }

    @Transactional
    public DiscountCode create(DiscountTerms terms) {
        if (repository.existsByCode(terms.code())) {
            throw new InvalidOperationException("Kod " + terms.code() + " już istnieje");
        }
        return repository.save(new DiscountCode(terms));
    }

    @Transactional
    public DiscountCode update(Long id, DiscountTerms terms) {
        DiscountCode code = getActive(id);
        if (!code.getCode().equals(terms.code()) && repository.existsByCode(terms.code())) {
            throw new InvalidOperationException("Kod " + terms.code() + " już istnieje");
        }
        code.apply(terms);
        return code;
    }

    /** Podgląd dla klienta: ile wyniesie rabat (bez zapisywania użycia). */
    @Transactional(readOnly = true)
    public AppliedDiscount preview(String code, DiscountScope where, BigDecimal goodsValue) {
        DiscountCode discount = repository.findByCodeAndDeletedAtIsNull(normalize(code))
                .orElseThrow(DiscountService::unknown);
        return new AppliedDiscount(discount.getCode(), discount.discountFor(goodsValue, where, today()));
    }

    /**
     * Użycie kodu w składanym zamówieniu (w jego transakcji): sprawdza warunki jeszcze raz i zwiększa licznik.
     * Pusty kod oznacza zamówienie bez rabatu.
     */
    @Transactional
    public Optional<AppliedDiscount> redeem(String code, DiscountScope where, BigDecimal goodsValue) {
        if (code == null || code.isBlank()) {
            return Optional.empty();
        }
        DiscountCode discount = repository.findForUpdateByCodeAndDeletedAtIsNull(normalize(code))
                .orElseThrow(DiscountService::unknown);
        BigDecimal amount = discount.discountFor(goodsValue, where, today());
        discount.use();
        return Optional.of(new AppliedDiscount(discount.getCode(), amount));
    }

    /** Oddaje użycie kodu anulowanego zamówienia. Kod usunięty albo nieznany jest pomijany. */
    @Transactional
    public void release(String code) {
        if (code != null && !code.isBlank()) {
            repository.findForUpdateByCodeAndDeletedAtIsNull(normalize(code)).ifPresent(DiscountCode::release);
        }
    }

    private LocalDate today() {
        return LocalDate.now(clock.withZone(SHOP_ZONE));
    }

    private static String normalize(String code) {
        return code == null ? "" : code.trim().toUpperCase(Locale.ROOT);
    }

    private static DiscountRejectedException unknown() {
        return new DiscountRejectedException("Nie ma takiego kodu rabatowego");
    }
}
