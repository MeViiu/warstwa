package pl.warstwa.api.web.payment;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import pl.warstwa.api.application.payment.PaymentService;
import pl.warstwa.api.application.payment.PaymentService.StartedPayment;
import pl.warstwa.api.domain.payment.Payment;
import pl.warstwa.api.domain.payment.PaymentKind;
import pl.warstwa.api.domain.payment.PaymentStatus;
import pl.warstwa.api.infrastructure.security.ShopKeyVerifier;
import pl.warstwa.api.web.publiccatalog.ShopKeyRejectedException;

import java.math.BigDecimal;

/**
 * Płatności online. Rozpoczęcie płatności i sprawdzenie jej stanu woła tylko serwer sklepu ({@code X-Shop-Key});
 * powiadomienia Stripe są przyjmowane wyłącznie z poprawnym podpisem.
 */
@RestController
@RequestMapping("/api/v1/public")
public class PublicPaymentController {

    private static final String KEY_HEADER = "X-Shop-Key";

    private final PaymentService service;
    private final ShopKeyVerifier keyVerifier;

    public PublicPaymentController(PaymentService service, ShopKeyVerifier keyVerifier) {
        this.service = service;
        this.keyVerifier = keyVerifier;
    }

    @PostMapping("/orders/{number}/payment")
    @ResponseStatus(HttpStatus.CREATED)
    public StartedPayment payOrder(@RequestHeader(value = KEY_HEADER, required = false) String key,
                                   @PathVariable String number, @RequestParam(defaultValue = "pl") String lang) {
        requireShop(key);
        return service.startForOrder(number, lang);
    }

    @PostMapping("/print-requests/{number}/payment")
    @ResponseStatus(HttpStatus.CREATED)
    public StartedPayment payPrint(@RequestHeader(value = KEY_HEADER, required = false) String key,
                                   @PathVariable String number, @RequestParam String code,
                                   @RequestParam(defaultValue = "pl") String lang) {
        requireShop(key);
        return service.startForPrint(number, code, lang);
    }

    @GetMapping("/payments/{publicId}")
    public PaymentView payment(@RequestHeader(value = KEY_HEADER, required = false) String key,
                               @PathVariable String publicId) {
        requireShop(key);
        return PaymentView.from(service.status(publicId));
    }

    @PostMapping("/payments/{publicId}/sandbox")
    public PaymentView sandbox(@RequestHeader(value = KEY_HEADER, required = false) String key,
                               @PathVariable String publicId, @Valid @RequestBody SandboxResult result) {
        requireShop(key);
        return PaymentView.from(service.sandboxResult(publicId, result.paid()));
    }

    /** Stripe wysyła tu zdarzenia; odpowiedź 400 przy złym podpisie, żeby podróbka niczego nie zmieniła. */
    @PostMapping("/payments/stripe/webhook")
    public ResponseEntity<Void> stripeWebhook(@RequestHeader(value = "Stripe-Signature", required = false) String signature,
                                              @RequestBody String payload) {
        return service.stripeEvent(payload, signature) ? ResponseEntity.ok().build() : ResponseEntity.badRequest().build();
    }

    private void requireShop(String key) {
        if (!keyVerifier.isValid(key)) {
            throw new ShopKeyRejectedException();
        }
    }

    public record SandboxResult(@NotNull Boolean paid) {
    }

    /** Tylko to, czego potrzebuje strona powrotu: bez danych klienta. */
    public record PaymentView(String publicId, PaymentKind kind, String reference, BigDecimal amount, PaymentStatus status,
                              boolean sandbox, BigDecimal refundedAmount) {

        static PaymentView from(Payment payment) {
            return new PaymentView(payment.getPublicId(), payment.getKind(), payment.getReference(), payment.getAmount(),
                    payment.getStatus(), "SANDBOX".equals(payment.getProvider()), payment.getRefundedAmount());
        }
    }
}
