package pl.warstwa.shop.cart;

import org.springframework.stereotype.Service;
import pl.warstwa.shop.catalog.CatalogClient;
import pl.warstwa.shop.catalog.CatalogProduct;
import pl.warstwa.shop.catalog.DiscountRejectedException;
import pl.warstwa.shop.catalog.ProductPersonalization;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Zmiany w koszyku zawsze sprawdzane z aktualnym stanem magazynu sprzedażowego i ustawieniami personalizacji. */
@Service
public class CartService {

    static final String SHOP_SCOPE = "SHOP";

    private final CatalogClient catalog;

    public CartService(CatalogClient catalog) {
        this.catalog = catalog;
    }

    /** {@code personalization}: napis klienta z karty produktu albo null. */
    public CatalogProduct add(Cart cart, String sku, String personalization, int quantity) {
        CatalogProduct product = catalog.product(sku).orElseThrow(() -> new ProductNotFoundException(sku));
        Cart.Item item = new Cart.Item(product.sku(), personalization);
        checkPersonalization(product, item);
        setChecked(cart, product, item, cart.quantityOf(item) + quantity);
        return product;
    }

    /**
     * Sprawdza kod dla obecnej zawartości koszyka i zapamiętuje go, jeśli serwer go przyjmie.
     * Liczba prób w sesji jest ograniczona, żeby nie dało się zgadywać kodów.
     */
    public void applyDiscountCode(Cart cart, String code) {
        if (!cart.registerCodeAttempt()) {
            throw new CartRejectedException("cart.discount.tooManyAttempts");
        }
        CartView view = view(cart);
        catalog.checkDiscount(code.trim(), SHOP_SCOPE, view.subtotal());
        cart.useDiscountCode(code);
    }

    public void update(Cart cart, Cart.Item item, int quantity) {
        if (quantity <= 0) {
            cart.remove(item);
            return;
        }
        CatalogProduct product = catalog.product(item.sku()).orElseThrow(() -> new ProductNotFoundException(item.sku()));
        setChecked(cart, product, item, quantity);
    }

    /**
     * Odświeża koszyk: usuwa produkty, których już nie ma, i pozycje z napisem, którego produkt już nie przyjmuje,
     * a ilości przycina do stanu magazynu (łącznie dla wszystkich napisów danego produktu).
     */
    public CartView view(Cart cart) {
        if (cart.isEmpty()) {
            return new CartView(List.of(), false);
        }
        Map<String, CatalogProduct> products = catalog.products().stream()
                .collect(Collectors.toMap(product -> product.sku().toUpperCase(Locale.ROOT), Function.identity()));
        Map<String, Integer> taken = new HashMap<>();
        List<CartView.Line> lines = new ArrayList<>();
        boolean changed = false;
        for (Map.Entry<Cart.Item, Integer> entry : List.copyOf(cart.lines().entrySet())) {
            Cart.Item item = entry.getKey();
            CatalogProduct product = products.get(item.sku());
            if (product == null || !product.orderable() || personalizationProblem(product, item) != null) {
                cart.remove(item);
                changed = true;
                continue;
            }
            int left = product.inStock() - taken.getOrDefault(item.sku(), 0);
            int quantity = Math.min(entry.getValue(), Math.min(left, Cart.MAX_PER_PRODUCT));
            if (quantity != entry.getValue()) {
                cart.set(item, quantity);
                changed = true;
            }
            if (quantity > 0) {
                taken.merge(item.sku(), quantity, Integer::sum);
                lines.add(new CartView.Line(product, item.personalization(), quantity));
            }
        }
        CartView view = new CartView(lines, changed);
        if (cart.discountCode() == null || lines.isEmpty()) {
            return view;
        }
        try {
            return new CartView(lines, changed, catalog.checkDiscount(cart.discountCode(), SHOP_SCOPE, view.subtotal()), null);
        } catch (DiscountRejectedException e) {
            // Kod przestał działać (np. koszyk spadł poniżej progu albo kod wygasł): zdejmujemy go i mówimy dlaczego.
            cart.useDiscountCode(null);
            return new CartView(lines, changed, null, e.getMessage());
        }
    }

    private static void checkPersonalization(CatalogProduct product, Cart.Item item) {
        CartRejectedException problem = personalizationProblem(product, item);
        if (problem != null) {
            throw problem;
        }
    }

    /** Te same zasady co na serwerze, ale z komunikatem w języku strony; null, gdy napis jest w porządku. */
    private static CartRejectedException personalizationProblem(CatalogProduct product, Cart.Item item) {
        ProductPersonalization option = product.personalization();
        String text = item.personalization();
        if (text == null) {
            return option != null && option.required() ? new CartRejectedException("cart.personalization.required") : null;
        }
        if (option == null) {
            return new CartRejectedException("cart.personalization.unavailable");
        }
        if (text.codePointCount(0, text.length()) > option.maxLength()) {
            return new CartRejectedException("cart.personalization.tooLong", option.maxLength());
        }
        if (!ProductPersonalization.ALLOWED.matcher(text).matches()) {
            return new CartRejectedException("cart.personalization.characters");
        }
        return null;
    }

    private static void setChecked(Cart cart, CatalogProduct product, Cart.Item item, int quantity) {
        if (!product.orderable()) {
            throw new CartRejectedException("cart.notOrderable");
        }
        if (quantity > Cart.MAX_PER_PRODUCT) {
            throw new CartRejectedException("cart.maxPerProduct", Cart.MAX_PER_PRODUCT);
        }
        int otherLines = cart.quantityOfProduct(product.sku()) - cart.quantityOf(item);
        if (otherLines + quantity > product.inStock()) {
            throw new CartRejectedException("cart.notEnough", product.inStock());
        }
        if (cart.quantityOf(item) == 0 && cart.isFull()) {
            throw new CartRejectedException("cart.full", Cart.MAX_LINES);
        }
        cart.set(item, quantity);
    }
}
