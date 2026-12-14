package pl.warstwa.api.web.publiccatalog;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import pl.warstwa.api.domain.common.CustomerLanguage;
import pl.warstwa.api.domain.inventory.Personalization;
import pl.warstwa.api.application.inventory.ProductService;
import pl.warstwa.api.application.order.OrderCommand;
import pl.warstwa.api.application.order.OrderService;
import pl.warstwa.api.domain.order.CustomerOrder;
import pl.warstwa.api.infrastructure.security.ShopKeyVerifier;

import java.math.BigDecimal;
import java.util.List;

/**
 * Zamówienia ze sklepu WWW. Przyjmuje je tylko serwer sklepu podpisany kluczem {@code X-Shop-Key};
 * klient w przeglądarce nigdy nie zna tego klucza. Ceny liczy serwer, nie sklep.
 */
@RestController
@RequestMapping("/api/v1/public/orders")
public class PublicOrderController {

    static final String KEY_HEADER = "X-Shop-Key";
    static final String WEB_SHOP = "sklep WWW";

    private final ShopKeyVerifier keyVerifier;
    private final ProductService productService;
    private final OrderService orderService;

    public PublicOrderController(ShopKeyVerifier keyVerifier, ProductService productService, OrderService orderService) {
        this.keyVerifier = keyVerifier;
        this.productService = productService;
        this.orderService = orderService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public PlacedOrder place(@RequestHeader(value = KEY_HEADER, required = false) String shopKey,
                             @Valid @RequestBody ShopOrderRequest request) {
        if (!keyVerifier.isValid(shopKey)) {
            throw new ShopKeyRejectedException();
        }
        List<OrderCommand.Line> lines = request.lines().stream()
                .map(line -> new OrderCommand.Line(productService.getActiveBySku(line.sku()).getId(), line.quantity(),
                        line.personalization()))
                .toList();
        CustomerOrder order = orderService.place(new OrderCommand(request.customerName(), request.customerEmail(), lines,
                request.discountCode(), request.language()), WEB_SHOP);
        return new PlacedOrder(order.getNumber(), order.total(), order.getDiscountCode(), order.getDiscountAmount());
    }

    public record ShopOrderRequest(
            @NotBlank @Size(max = 120) String customerName,
            @NotBlank @Email @Size(max = 160) String customerEmail,
            @NotEmpty @Size(max = 20) List<@Valid Line> lines,
            @Size(max = 30) String discountCode,
            CustomerLanguage language) {

        public record Line(@NotBlank @Size(max = 40) String sku, @Positive @Max(50) int quantity,
                           @Size(max = Personalization.MAX_TEXT) String personalization) {
        }
    }

    public record PlacedOrder(String number, BigDecimal total, String discountCode, BigDecimal discountAmount) {
    }
}
