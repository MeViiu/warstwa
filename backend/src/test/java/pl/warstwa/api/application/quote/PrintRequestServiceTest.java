package pl.warstwa.api.application.quote;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import pl.warstwa.api.application.discount.AppliedDiscount;
import pl.warstwa.api.application.discount.DiscountService;
import pl.warstwa.api.application.notification.CustomerNotifications;
import pl.warstwa.api.domain.common.InvalidOperationException;
import pl.warstwa.api.domain.common.NotFoundException;
import pl.warstwa.api.domain.discount.DiscountScope;
import pl.warstwa.api.domain.inventory.FilamentMaterial;
import pl.warstwa.api.domain.quote.CustomerDetails;
import pl.warstwa.api.domain.quote.ModelAnalysis;
import pl.warstwa.api.domain.quote.PricingValues;
import pl.warstwa.api.domain.quote.PrintQuality;
import pl.warstwa.api.domain.quote.PrintRequest;
import pl.warstwa.api.domain.quote.PrintRequestStatus;
import pl.warstwa.api.domain.quote.QuoteCalculator;
import pl.warstwa.api.domain.quote.QuoteOptions;
import pl.warstwa.api.domain.quote.ShippingMethod;
import pl.warstwa.api.domain.quote.TestModels;
import pl.warstwa.api.infrastructure.persistence.PrintRequestRepository;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PrintRequestServiceTest {

    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-11-05T10:00:00Z"), ZoneOffset.UTC);
    private static final QuoteOptions OPTIONS = new QuoteOptions(FilamentMaterial.PLA, PrintQuality.STANDARD, 20, 1, null, 100);

    @Mock
    private PrintRequestRepository repository;
    @Mock
    private ModelAnalyzer analyzer;
    @Mock
    private PricingService pricing;
    @Mock
    private CustomerNotifications notifications;
    @Mock
    private DiscountService discounts;

    private PrintRequestService service;

    @BeforeEach
    void setUp() {
        service = new PrintRequestService(repository, analyzer, new QuoteCalculator(), pricing, notifications, discounts, CLOCK);
    }

    private PrintRequest draft() {
        return new PrintRequest("token-1", "kostka.stl", new byte[]{1}, TestModels.cube(20), OPTIONS,
                new QuoteCalculator().quote(TestModels.cube(20), OPTIONS, PricingValues.defaults()));
    }

    private static CustomerDetails pickup() {
        return new CustomerDetails("Anna Nowak", "anna@example.com", null, ShippingMethod.PICKUP, null, null, null, null);
    }

    @Test
    void createDraftAnalyzesPricesAndSavesWithRandomToken() {
        when(analyzer.analyze(any())).thenReturn(ModelAnalysis.single(TestModels.cube(20)));
        when(pricing.current()).thenReturn(PricingValues.defaults());
        when(repository.save(any(PrintRequest.class))).thenAnswer(invocation -> invocation.getArgument(0));

        PrintRequest first = service.createDraft("kostka.stl", new byte[]{1}, OPTIONS);
        PrintRequest second = service.createDraft("kostka.stl", new byte[]{1}, OPTIONS);

        assertThat(first.isDraft()).isTrue();
        assertThat(first.getDraftToken()).hasSize(43).isNotEqualTo(second.getDraftToken());
        assertThat(first.getQuote().price()).isPositive();
    }

    @Test
    void draftIsVisibleOnlyWithItsOwnToken() {
        PrintRequest draft = draft();
        when(repository.findById(1L)).thenReturn(Optional.of(draft));

        assertThat(service.draft(1L, "token-1")).isSameAs(draft);
        assertThatThrownBy(() -> service.draft(1L, "obcy")).isInstanceOf(NotFoundException.class);
        assertThatThrownBy(() -> service.draft(1L, null)).isInstanceOf(NotFoundException.class);
    }

    @Test
    void requoteRecalculatesPriceForNewOptions() {
        PrintRequest draft = draft();
        when(repository.findById(1L)).thenReturn(Optional.of(draft));
        when(pricing.current()).thenReturn(PricingValues.defaults());
        var before = draft.getQuote().price();

        service.requote(1L, "token-1", new QuoteOptions(FilamentMaterial.PLA, PrintQuality.FINE, 100, 4, null, 100));

        assertThat(draft.getQuote().price()).isGreaterThan(before);
        assertThat(draft.options().quantity()).isEqualTo(4);
    }

    @Test
    void orderAssignsNumberTrackingCodeAndShipping() {
        PrintRequest draft = draft();
        when(repository.findById(1L)).thenReturn(Optional.of(draft));
        when(repository.countByNumberIsNotNull()).thenReturn(4L);
        when(pricing.current()).thenReturn(PricingValues.defaults());

        PrintRequest ordered = service.order(1L, "token-1", pickup(), null);

        assertThat(ordered.getNumber()).isEqualTo("D-2611-0005");
        assertThat(ordered.getTrackingCode()).matches("[A-HJ-NP-Z2-9]{8}");
        assertThat(ordered.getStatus()).isEqualTo(PrintRequestStatus.NEW);
        assertThat(ordered.getShippingPrice()).isEqualByComparingTo("0");
        assertThatThrownBy(() -> service.draft(1L, "token-1")).isInstanceOf(NotFoundException.class);
    }

    @Test
    void trackingNeedsBothNumberAndCodeAndGivesTheSameAnswerForEitherMistake() {
        PrintRequest draft = draft();
        draft.order("D-2611-0001", "ABCD2345", pickup(), java.math.BigDecimal.ZERO, CLOCK);
        when(repository.findByNumber("D-2611-0001")).thenReturn(Optional.of(draft));
        when(repository.findByNumber("D-2611-0002")).thenReturn(Optional.empty());

        assertThat(service.track(" d-2611-0001 ", " abcd2345 ")).isSameAs(draft);
        assertThatThrownBy(() -> service.track("D-2611-0001", "ZLYKOD22")).isInstanceOf(NotFoundException.class);
        assertThatThrownBy(() -> service.track("D-2611-0001", null)).isInstanceOf(NotFoundException.class);
        assertThatThrownBy(() -> service.track("D-2611-0002", "ABCD2345")).isInstanceOf(NotFoundException.class);
        assertThatThrownBy(() -> service.track(null, "ABCD2345")).isInstanceOf(NotFoundException.class);
    }

    @Test
    void staffSeeOrderedRequestsButNotDrafts() {
        PrintRequest draft = draft();
        when(repository.findById(1L)).thenReturn(Optional.of(draft));
        when(repository.findByStatusNotOrderByOrderedAtDesc(PrintRequestStatus.DRAFT)).thenReturn(List.of());

        assertThatThrownBy(() -> service.get(1L)).isInstanceOf(NotFoundException.class);
        assertThat(service.ordered()).isEmpty();
    }

    @Test
    void staffChangeStatusAndRejectionNeedsReason() {
        PrintRequest request = draft();
        request.order("D-1", "ABCD2345", pickup(), java.math.BigDecimal.ZERO, CLOCK);
        when(repository.findById(1L)).thenReturn(Optional.of(request));

        assertThatThrownBy(() -> service.changeStatus(1L, PrintRequestStatus.REJECTED, "kierownik", " "))
                .isInstanceOf(InvalidOperationException.class);
        service.changeStatus(1L, PrintRequestStatus.ACCEPTED, "kierownik", "Start jutro");

        assertThat(request.getStatus()).isEqualTo(PrintRequestStatus.ACCEPTED);
        assertThat(request.getStaffNote()).isEqualTo("Start jutro");
    }

    @Test
    void alternativesSkipMaterialsThatDoNotFit() {
        PrintRequest request = draft();
        when(pricing.current()).thenReturn(PricingValues.defaults());

        assertThat(service.alternatives(request)).containsKeys(FilamentMaterial.PLA, FilamentMaterial.PETG);
    }

    @Test
    void abandonedDraftsAreDeletedAfterADay() {
        List<PrintRequest> old = List.of(draft());
        when(repository.findByStatusAndCreatedAtBefore(PrintRequestStatus.DRAFT, Instant.parse("2026-11-04T10:00:00Z")))
                .thenReturn(old);

        service.purgeAbandonedDrafts();

        verify(repository).deleteAll(old);
    }

    @Test
    void countsRequestsAwaitingReview() {
        when(repository.countByStatus(PrintRequestStatus.NEW)).thenReturn(2L);

        assertThat(service.countAwaitingReview()).isEqualTo(2L);
    }

    @Test
    void thumbnailAndModelOfMissingRequestAreNotFound() {
        when(repository.findById(9L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.model(9L)).isInstanceOf(NotFoundException.class);
        assertThatThrownBy(() -> service.plateThumbnail(9L, 1)).isInstanceOf(NotFoundException.class);
    }

    @Test
    void discountReducesPrintPriceNotShippingAndIsGivenBackOnRejection() {
        PrintRequest draft = draft();
        when(repository.findById(1L)).thenReturn(Optional.of(draft));
        when(repository.countByNumberIsNotNull()).thenReturn(0L);
        when(pricing.current()).thenReturn(PricingValues.defaults());
        var price = draft.getQuote().price();
        when(discounts.redeem("JESIEN", DiscountScope.PRINT, price))
                .thenReturn(Optional.of(new AppliedDiscount("JESIEN", new java.math.BigDecimal("5.00"))));

        PrintRequest ordered = service.order(1L, "token-1", pickup(), "JESIEN");
        assertThat(ordered.getDiscountCode()).isEqualTo("JESIEN");
        assertThat(ordered.total()).isEqualByComparingTo(price.subtract(new java.math.BigDecimal("5.00")));

        when(repository.findById(2L)).thenReturn(Optional.of(ordered));
        service.changeStatus(2L, PrintRequestStatus.REJECTED, "kierownik", "Za duży model");
        verify(discounts).release("JESIEN");
    }
}
