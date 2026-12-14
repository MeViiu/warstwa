package pl.warstwa.api.web.report;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import pl.warstwa.api.application.report.SalesReportService;
import pl.warstwa.api.domain.report.SalesPeriod;
import pl.warstwa.api.domain.report.SalesReport;
import pl.warstwa.api.infrastructure.security.Roles;

import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.LocalDate;

/** Raport sprzedaży (właściciel i kierownik). Bez dat: ostatnie 30 dni łącznie z dzisiejszym. */
@RestController
@RequestMapping("/api/v1/reports/sales")
public class ReportController {

    static final int DEFAULT_DAYS = 30;

    private final SalesReportService service;
    private final Clock clock;

    public ReportController(SalesReportService service, Clock clock) {
        this.service = service;
        this.clock = clock;
    }

    @GetMapping
    @PreAuthorize(Roles.REPORTS)
    public SalesReport report(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                              @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return service.report(period(from, to));
    }

    @GetMapping("/csv")
    @PreAuthorize(Roles.REPORTS)
    public ResponseEntity<byte[]> csv(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                                      @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        SalesPeriod period = period(from, to);
        return ResponseEntity.ok()
                .contentType(new MediaType("text", "csv", StandardCharsets.UTF_8))
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment()
                        .filename("sprzedaz-" + period.from() + "-" + period.to() + ".csv").build().toString())
                .body(service.csv(period).getBytes(StandardCharsets.UTF_8));
    }

    private SalesPeriod period(LocalDate from, LocalDate to) {
        LocalDate end = to == null ? LocalDate.now(clock.withZone(SalesPeriod.ZONE)) : to;
        return new SalesPeriod(from == null ? end.minusDays(DEFAULT_DAYS - 1L) : from, end);
    }
}
