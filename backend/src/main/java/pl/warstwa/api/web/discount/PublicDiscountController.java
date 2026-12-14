package pl.warstwa.api.web.discount;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import pl.warstwa.api.application.discount.AppliedDiscount;
import pl.warstwa.api.application.discount.DiscountService;
import pl.warstwa.api.domain.discount.DiscountScope;
import pl.warstwa.api.infrastructure.security.ShopKeyVerifier;
import pl.warstwa.api.web.publiccatalog.ShopKeyRejectedException;

import java.math.BigDecimal;

/** Podgląd rabatu w koszyku. Niczego nie zapisuje: kod jest sprawdzany ponownie przy składaniu zamówienia. */
@RestController
@RequestMapping("/api/v1/public/discounts")
public class PublicDiscountController {

    private final DiscountService service;
    private final ShopKeyVerifier keyVerifier;

    public PublicDiscountController(DiscountService service, ShopKeyVerifier keyVerifier) {
        this.service = service;
        this.keyVerifier = keyVerifier;
    }

    @PostMapping("/check")
    public AppliedDiscount check(@RequestHeader(value = "X-Shop-Key", required = false) String key,
                                 @Valid @RequestBody CheckRequest request) {
        if (!keyVerifier.isValid(key)) {
            throw new ShopKeyRejectedException();
        }
        return service.preview(request.code(), request.scope(), request.goodsValue());
    }

    public record CheckRequest(@NotBlank @Size(max = 30) String code, @NotNull DiscountScope scope,
                               @NotNull @PositiveOrZero BigDecimal goodsValue) {
    }
}
