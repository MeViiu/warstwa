package pl.warstwa.api.web.payment;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import pl.warstwa.api.application.payment.RefundCommand;
import pl.warstwa.api.application.payment.RefundService;
import pl.warstwa.api.domain.payment.Refund;
import pl.warstwa.api.domain.payment.RefundMethod;
import pl.warstwa.api.infrastructure.security.CurrentUser;
import pl.warstwa.api.infrastructure.security.Roles;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

/** Zwroty pieniędzy. Wykonać zwrot może właściciel albo kierownik; historię widzi każdy, kto widzi zamówienie. */
@RestController
@RequestMapping("/api/v1")
public class RefundController {

    private final RefundService service;

    public RefundController(RefundService service) {
        this.service = service;
    }

    @PostMapping("/orders/{id}/refunds")
    @PreAuthorize(Roles.REFUNDS)
    @ResponseStatus(HttpStatus.CREATED)
    public RefundResponse refundOrder(@PathVariable Long id, @Valid @RequestBody RefundRequest request) {
        return RefundResponse.from(service.refundOrder(id, request.toCommand(), CurrentUser.username()));
    }

    @GetMapping("/orders/{id}/refunds")
    @PreAuthorize(Roles.ORDERS)
    public List<RefundResponse> orderRefunds(@PathVariable Long id) {
        return service.forOrder(id).stream().map(RefundResponse::from).toList();
    }

    @PostMapping("/print-requests/{id}/refunds")
    @PreAuthorize(Roles.REFUNDS)
    @ResponseStatus(HttpStatus.CREATED)
    public RefundResponse refundPrint(@PathVariable Long id, @Valid @RequestBody RefundRequest request) {
        return RefundResponse.from(service.refundPrint(id, request.toCommand(), CurrentUser.username()));
    }

    @GetMapping("/print-requests/{id}/refunds")
    @PreAuthorize(Roles.PRINT_REQUESTS)
    public List<RefundResponse> printRefunds(@PathVariable Long id) {
        return service.forPrint(id).stream().map(RefundResponse::from).toList();
    }

    /** Bez kwoty zwracane jest wszystko, co jeszcze zostało do zwrotu. */
    public record RefundRequest(@DecimalMin("0.01") @Digits(integer = 8, fraction = 2) BigDecimal amount,
                                @NotBlank @Size(max = Refund.MAX_REASON) String reason, boolean cancel) {

        RefundCommand toCommand() {
            return new RefundCommand(amount, reason, cancel);
        }
    }

    public record RefundResponse(Long id, String reference, BigDecimal amount, String reason, RefundMethod method,
                                 boolean cancelled, String createdBy, Instant createdAt) {

        static RefundResponse from(Refund refund) {
            return new RefundResponse(refund.getId(), refund.getReference(), refund.getAmount(), refund.getReason(),
                    refund.getMethod(), refund.isCancelled(), refund.getCreatedBy(), refund.getCreatedAt());
        }
    }
}
