package pl.warstwa.api.application.report;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pl.warstwa.api.application.payment.PaymentService;
import pl.warstwa.api.domain.order.CustomerOrder;
import pl.warstwa.api.domain.order.OrderStatus;
import pl.warstwa.api.domain.order.OrderStatusChange;
import pl.warstwa.api.domain.payment.RefundMethod;
import pl.warstwa.api.domain.quote.PrintRequest;
import pl.warstwa.api.domain.report.RefundEntry;
import pl.warstwa.api.domain.report.Sale;
import pl.warstwa.api.domain.report.SaleChannel;
import pl.warstwa.api.domain.report.SalesCsv;
import pl.warstwa.api.domain.report.SalesPeriod;
import pl.warstwa.api.domain.report.SalesReport;
import pl.warstwa.api.infrastructure.persistence.OrderRepository;
import pl.warstwa.api.infrastructure.persistence.PrintRequestRepository;
import pl.warstwa.api.infrastructure.persistence.RefundRepository;

import java.math.BigDecimal;
import java.util.List;
import java.util.stream.Stream;

/** Zbiera wpłaty i zwroty z okresu: opłacone zamówienia ze sklepu, opłacone zlecenia druku i zwroty. */
@Service
public class SalesReportService {

    private final OrderRepository orders;
    private final PrintRequestRepository printRequests;
    private final RefundRepository refunds;

    public SalesReportService(OrderRepository orders, PrintRequestRepository printRequests, RefundRepository refunds) {
        this.orders = orders;
        this.printRequests = printRequests;
        this.refunds = refunds;
    }

    @Transactional(readOnly = true)
    public SalesReport report(SalesPeriod period) {
        return SalesReport.of(period, sales(period), refunds(period));
    }

    @Transactional(readOnly = true)
    public String csv(SalesPeriod period) {
        return SalesCsv.write(sales(period), refunds(period));
    }

    private List<Sale> sales(SalesPeriod period) {
        Stream<Sale> shop = orders.findStatusChanges(OrderStatus.PAID, period.start(), period.end()).stream()
                .map(SalesReportService::shopSale);
        Stream<Sale> print = printRequests
                .findByPaidAtGreaterThanEqualAndPaidAtLessThanOrderByPaidAt(period.start(), period.end()).stream()
                .map(SalesReportService::printSale);
        return Stream.concat(shop, print).toList();
    }

    private List<RefundEntry> refunds(SalesPeriod period) {
        return refunds.findByCreatedAtGreaterThanEqualAndCreatedAtLessThanOrderByCreatedAt(period.start(), period.end())
                .stream()
                .map(refund -> new RefundEntry(refund.getCreatedAt(), refund.getReference(), refund.getAmount(),
                        refund.getReason(), refund.getMethod() == RefundMethod.ONLINE))
                .toList();
    }

    private static Sale shopSale(OrderStatusChange paid) {
        CustomerOrder order = paid.getOrder();
        List<Sale.SoldItem> items = order.getItems().stream()
                .map(item -> new Sale.SoldItem(item.getProduct().getName(), item.getQuantity(),
                        item.getUnitPrice().multiply(BigDecimal.valueOf(item.getQuantity()))))
                .toList();
        return new Sale(paid.getCreatedAt(), SaleChannel.SHOP, order.getNumber(), order.getCustomerName(), order.total(),
                order.getDiscountAmount(), order.getDiscountCode(), PaymentService.PAID_BY.equals(paid.getChangedBy()),
                items);
    }

    private static Sale printSale(PrintRequest request) {
        Sale.SoldItem item = new Sale.SoldItem("Druk z pliku (" + request.options().material().name() + ")",
                request.options().quantity(), request.getQuote().price());
        return new Sale(request.getPaidAt(), SaleChannel.PRINT, request.getNumber(), request.getCustomerName(),
                request.total(), request.getDiscountAmount(), request.getDiscountCode(), true, List.of(item));
    }
}
