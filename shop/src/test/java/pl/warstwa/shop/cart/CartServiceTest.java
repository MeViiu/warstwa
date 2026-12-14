package pl.warstwa.shop.cart;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import pl.warstwa.shop.catalog.CatalogClient;
import pl.warstwa.shop.catalog.CatalogProduct;
import pl.warstwa.shop.catalog.TestProducts;

import java.math.BigDecimal;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class CartServiceTest {

    private static final CatalogProduct KEYRING = TestProducts.simple("BRL-LOGO", "Brelok z logo", "Logo Keyring", "15.00", "IN_STOCK", 3);
    private static final CatalogProduct ORGANISER = TestProducts.simple("ORG", "Organizer", null, "59.00", "MADE_TO_ORDER", 0);

    private final CatalogClient catalog = mock(CatalogClient.class);
    private final CartService service = new CartService(catalog);
    private final Cart cart = new Cart();

    @BeforeEach
    void setUp() {
        when(catalog.product("BRL-LOGO")).thenReturn(Optional.of(KEYRING));
        when(catalog.product("ORG")).thenReturn(Optional.of(ORGANISER));
        when(catalog.product("NIE-MA")).thenReturn(Optional.empty());
    }

    @Test
    void addsProductWithinStock() {
        service.add(cart, "BRL-LOGO", null, 2);
        service.add(cart, "BRL-LOGO", null, 1);

        assertThat(cart.quantityOf(Cart.Item.of("BRL-LOGO"))).isEqualTo(3);
    }

    @Test
    void refusesMoreThanInStock() {
        service.add(cart, "BRL-LOGO", null, 2);

        assertThatThrownBy(() -> service.add(cart, "BRL-LOGO", null, 2))
                .isInstanceOf(CartRejectedException.class)
                .satisfies(e -> {
                    CartRejectedException rejected = (CartRejectedException) e;
                    assertThat(rejected.messageKey()).isEqualTo("cart.notEnough");
                    assertThat(rejected.messageArgs()).containsExactly(3);
                });
        assertThat(cart.quantityOf(Cart.Item.of("BRL-LOGO"))).isEqualTo(2);
    }

    @Test
    void madeToOrderProductCannotBeAdded() {
        assertThatThrownBy(() -> service.add(cart, "ORG", null, 1))
                .isInstanceOf(CartRejectedException.class)
                .hasMessage("cart.notOrderable");
    }

    @Test
    void unknownProductIsNotFound() {
        assertThatThrownBy(() -> service.add(cart, "NIE-MA", null, 1)).isInstanceOf(ProductNotFoundException.class);
    }

    @Test
    void updateToZeroRemovesWithoutAskingServer() {
        cart.add(Cart.Item.of("BRL-LOGO"), 1);

        service.update(cart, Cart.Item.of("BRL-LOGO"), 0);

        assertThat(cart.isEmpty()).isTrue();
        verify(catalog, never()).products();
    }

    @Test
    void updateChecksStock() {
        cart.add(Cart.Item.of("BRL-LOGO"), 1);

        service.update(cart, Cart.Item.of("BRL-LOGO"), 3);
        assertThat(cart.quantityOf(Cart.Item.of("BRL-LOGO"))).isEqualTo(3);

        assertThatThrownBy(() -> service.update(cart, Cart.Item.of("BRL-LOGO"), 4)).isInstanceOf(CartRejectedException.class);
    }

    @Test
    void viewUsesCurrentPricesAndRemovesUnavailableProducts() {
        cart.add(Cart.Item.of("BRL-LOGO"), 2);
        cart.add(Cart.Item.of("ORG"), 1);
        cart.add(Cart.Item.of("NIE-MA"), 1);
        when(catalog.products()).thenReturn(List.of(KEYRING, ORGANISER));

        CartView view = service.view(cart);

        assertThat(view.lines()).extracting(line -> line.product().sku()).containsExactly("BRL-LOGO");
        assertThat(view.total()).isEqualByComparingTo("30.00");
        assertThat(view.changed()).isTrue();
        assertThat(cart.lines()).containsOnlyKeys(Cart.Item.of("BRL-LOGO"));
    }

    @Test
    void viewTrimsQuantityToStock() {
        cart.add(Cart.Item.of("BRL-LOGO"), 10);
        when(catalog.products()).thenReturn(List.of(KEYRING));

        CartView view = service.view(cart);

        assertThat(view.lines().get(0).quantity()).isEqualTo(3);
        assertThat(view.changed()).isTrue();
        assertThat(cart.quantityOf(Cart.Item.of("BRL-LOGO"))).isEqualTo(3);
    }

    @Test
    void unchangedCartIsNotMarkedChanged() {
        cart.add(Cart.Item.of("BRL-LOGO"), 1);
        when(catalog.products()).thenReturn(List.of(KEYRING));

        assertThat(service.view(cart).changed()).isFalse();
        assertThat(service.view(new Cart()).isEmpty()).isTrue();
    }

    @Test
    void personalizedTextsAreSeparateLinesWithSurchargeAndSharedStock() {
        CatalogProduct named = TestProducts.personalized("BRL-IMIE", 4);
        when(catalog.product("BRL-IMIE")).thenReturn(Optional.of(named));
        when(catalog.products()).thenReturn(List.of(named));

        service.add(cart, "BRL-IMIE", " Ania ", 2);
        service.add(cart, "BRL-IMIE", "Zoë", 1);
        assertThatThrownBy(() -> service.add(cart, "BRL-IMIE", "Ola", 2))
                .isInstanceOf(CartRejectedException.class).hasMessage("cart.notEnough");
        assertThatThrownBy(() -> service.update(cart, new Cart.Item("BRL-IMIE", "Zoë"), 3))
                .isInstanceOf(CartRejectedException.class).hasMessage("cart.notEnough");
        service.update(cart, new Cart.Item("BRL-IMIE", "Zoë"), 2);

        CartView view = service.view(cart);
        assertThat(view.lines()).extracting(CartView.Line::personalization).containsExactly("Ania", "Zoë");
        assertThat(view.lines().get(0).unitPrice()).isEqualByComparingTo("15.00");
        assertThat(view.subtotal()).isEqualByComparingTo("60.00");
        assertThat(view.changed()).isFalse();
    }

    @Test
    void personalizationIsCheckedWithMessagesInShopLanguage() {
        CatalogProduct named = TestProducts.personalized("BRL-IMIE", 10);
        when(catalog.product("BRL-IMIE")).thenReturn(Optional.of(named));

        assertThatThrownBy(() -> service.add(cart, "BRL-IMIE", "  ", 1)).hasMessage("cart.personalization.required");
        assertThatThrownBy(() -> service.add(cart, "BRL-IMIE", "Aleksandra", 1))
                .isInstanceOf(CartRejectedException.class).hasMessage("cart.personalization.tooLong")
                .satisfies(e -> assertThat(((CartRejectedException) e).messageArgs()).containsExactly(8));
        assertThatThrownBy(() -> service.add(cart, "BRL-IMIE", "Ania 😀", 1)).hasMessage("cart.personalization.characters");
        assertThatThrownBy(() -> service.add(cart, "BRL-IMIE", "<b>", 1)).hasMessage("cart.personalization.characters");
        assertThatThrownBy(() -> service.add(cart, "BRL-LOGO", "Ania", 1)).hasMessage("cart.personalization.unavailable");
        assertThat(cart.isEmpty()).isTrue();
    }

    @Test
    void lineWithTextTheProductNoLongerAcceptsIsDropped() {
        cart.add(new Cart.Item("BRL-LOGO", "Ania"), 1);
        cart.add(Cart.Item.of("BRL-IMIE"), 1);
        when(catalog.products()).thenReturn(List.of(KEYRING, TestProducts.personalized("BRL-IMIE", 5)));

        CartView view = service.view(cart);

        assertThat(view.isEmpty()).isTrue();
        assertThat(view.changed()).isTrue();
        assertThat(cart.isEmpty()).isTrue();
    }

    @Test
    void cartHoldsLimitedNumberOfLines() {
        CatalogProduct named = TestProducts.personalized("BRL-IMIE", 50);
        when(catalog.product("BRL-IMIE")).thenReturn(Optional.of(named));
        for (int i = 0; i < Cart.MAX_LINES; i++) {
            service.add(cart, "BRL-IMIE", "Imię" + i, 1);
        }

        assertThatThrownBy(() -> service.add(cart, "BRL-IMIE", "Nowe", 1)).hasMessage("cart.full");
        service.add(cart, "BRL-IMIE", "Imię0", 1);
        assertThat(cart.quantityOf(new Cart.Item("BRL-IMIE", "Imię0"))).isEqualTo(2);
    }
}
