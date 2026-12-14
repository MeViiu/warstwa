package pl.warstwa.api.application.report;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;
import pl.warstwa.api.application.payment.PaymentService;
import pl.warstwa.api.domain.inventory.FilamentMaterial;
import pl.warstwa.api.domain.inventory.Product;
import pl.warstwa.api.domain.order.CustomerOrder;
import pl.warstwa.api.domain.order.OrderStatus;
import pl.warstwa.api.domain.order.OrderStatusChange;
import pl.warstwa.api.domain.payment.Refund;
import pl.warstwa.api.domain.payment.PaymentKind;
import pl.warstwa.api.domain.payment.RefundMethod;
import pl.warstwa.api.domain.quote.CustomerDetails;
import pl.warstwa.api.domain.quote.PricingValues;
import pl.warstwa.api.domain.quote.PrintQuality;
import pl.warstwa.api.domain.quote.PrintRequest;
import pl.warstwa.api.domain.quote.QuoteCalculator;
import pl.warstwa.api.domain.quote.QuoteOptions;
import pl.warstwa.api.domain.quote.ShippingMethod;
import pl.warstwa.api.domain.quote.TestModels;
import pl.warstwa.api.domain.report.SalesPeriod;
import pl.warstwa.api.domain.report.SalesReport;
import pl.warstwa.api.infrastructure.persistence.OrderRepository;
import pl.warstwa.api.infrastructure.persistence.PrintRequestRepository;
import pl.warstwa.api.infrastructure.persistence.RefundRepository;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SalesReportServiceTest {

    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-11-13T12:00:00Z"), ZoneOffset.UTC);
    private static final SalesPeriod NOVEMBER = new SalesPeriod(LocalDate.parse("2026-11-01"), LocalDate.parse("2026-11-30"));

    @Mock
    private OrderRepository orders;
    @Mock
    private PrintRequestRepository printRequests;
    @Mock
    private RefundRepository refunds;

    private SalesReportService service() {
        return new SalesReportService(orders, printRequests, refunds);
    }

    @Test
    void paidPrintRequestIsInTheReportAndCsv() {
        QuoteOptions options = new QuoteOptions(FilamentMaterial.PLA, PrintQuality.STANDARD, 20, 1, null, 100);
        PrintRequest paid = new PrintRequest("t", "smok.stl", new byte[]{1}, TestModels.cube(50), options,
                new QuoteCalculator().quote(TestModels.cube(50), options, PricingValues.defaults()));
        paid.order("D-1", "ABCD2345", new CustomerDetails("Anna", "a@example.com", null, ShippingMethod.PICKUP,
                null, null, null, null), BigDecimal.ZERO, CLOCK);
        paid.markPaid(CLOCK);
        when(printRequests.findByPaidAtGreaterThanEqualAndPaidAtLessThanOrderByPaidAt(any(), any()))
                .thenReturn(List.of(paid));

        SalesReport report = service().report(NOVEMBER);

        assertThat(report.totals().print()).isEqualByComparingTo(paid.total());
        assertThat(report.totals().printCount()).isEqualTo(1);
        assertThat(service().csv(NOVEMBER)).contains("D-1").contains("Anna");
    }

    @Test
    void shopSalesComeFromPaidStatusChangesAndRefundsAreListed() {
        CustomerOrder order = new CustomerOrder("W-1", "Jan Kowalski", "jan@example.com", "sklep");
        order.addItem(new Product("BRL", "Brelok", new BigDecimal("20"), BigDecimal.TEN, BigDecimal.ONE, null), 2);
        order.changeStatus(OrderStatus.PAID, PaymentService.PAID_BY);
        OrderStatusChange paidChange = order.getHistory().get(1);
        ReflectionTestUtils.setField(paidChange, "createdAt", Instant.parse("2026-11-10T10:00:00Z"));
        when(orders.findStatusChanges(any(), any(), any())).thenReturn(List.of(paidChange));
        Refund refund = new Refund(PaymentKind.ORDER, "W-1", new BigDecimal("10"), "Rysa",
                RefundMethod.ONLINE, "re_1", false, "kierownik");
        ReflectionTestUtils.setField(refund, "createdAt", Instant.parse("2026-11-11T10:00:00Z"));
        when(refunds.findByCreatedAtGreaterThanEqualAndCreatedAtLessThanOrderByCreatedAt(any(), any()))
                .thenReturn(List.of(refund));

        SalesReport report = service().report(NOVEMBER);

        assertThat(report.totals().shop()).isEqualByComparingTo("40");
        assertThat(report.totals().shopCount()).isEqualTo(1);
        assertThat(service().csv(NOVEMBER)).contains("W-1").contains("Rysa");
    }
}
