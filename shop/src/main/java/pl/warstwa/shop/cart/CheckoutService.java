package pl.warstwa.shop.cart;

import org.springframework.stereotype.Service;
import pl.warstwa.shop.catalog.CatalogClient;
import pl.warstwa.shop.catalog.OrderRequest;
import pl.warstwa.shop.catalog.PlacedOrder;

import java.util.List;
import java.util.Locale;

@Service
public class CheckoutService {

    private final CartService cartService;
    private final CatalogClient catalog;

    public CheckoutService(CartService cartService, CatalogClient catalog) {
        this.cartService = cartService;
        this.catalog = catalog;
    }

    /**
     * Składa zamówienie z aktualnego koszyka. Jeśli od ostatniego wyświetlenia coś się zmieniło
     * w magazynie, zamówienie nie jest wysyłane, żeby klient zobaczył nowy stan koszyka.
     */
    public PlacedOrder place(Cart cart, CheckoutForm form, Locale locale) {
        CartView view = cartService.view(cart);
        if (view.isEmpty()) {
            throw new CartRejectedException("cart.empty");
        }
        if (view.changed()) {
            throw new CartRejectedException("cart.changed");
        }
        List<OrderRequest.Line> lines = view.lines().stream()
                .map(line -> new OrderRequest.Line(line.product().sku(), line.quantity(), line.personalization()))
                .toList();
        String code = view.discount() == null ? null : view.discount().code();
        PlacedOrder placed = catalog.placeOrder(new OrderRequest(form.getName().trim(), form.getEmail().trim(), lines, code,
                language(locale)));
        cart.clear();
        return placed;
    }

    /** Język maili: angielski dla angielskiej wersji sklepu, w pozostałych przypadkach polski. */
    public static String language(Locale locale) {
        return "en".equals(locale.getLanguage()) ? "EN" : "PL";
    }
}
