package pl.warstwa.shop.cart;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CartTest {

    private final Cart cart = new Cart();

    private static Cart.Item item(String sku) {
        return Cart.Item.of(sku);
    }

    @Test
    void addingSameProductMergesQuantities() {
        cart.add(item("brl-logo"), 2);
        cart.add(item(" BRL-LOGO "), 3);

        assertThat(cart.quantityOf(item("BRL-LOGO"))).isEqualTo(5);
        assertThat(cart.lines()).containsOnlyKeys(item("BRL-LOGO"));
        assertThat(cart.itemCount()).isEqualTo(5);
    }

    @Test
    void differentTextsAreSeparateLinesOfOneProduct() {
        cart.add(new Cart.Item("BRL-IMIE", "Ania"), 2);
        cart.add(new Cart.Item("brl-imie", "  Ania "), 1);
        cart.add(new Cart.Item("BRL-IMIE", "Zoë   Łucja"), 1);
        cart.add(new Cart.Item("BRL-IMIE", " "), 4);

        assertThat(cart.lines()).containsOnlyKeys(new Cart.Item("BRL-IMIE", "Ania"),
                new Cart.Item("BRL-IMIE", "Zoë Łucja"), item("BRL-IMIE"));
        assertThat(cart.quantityOf(new Cart.Item("BRL-IMIE", "Ania"))).isEqualTo(3);
        assertThat(cart.quantityOfProduct("brl-imie")).isEqualTo(8);
        assertThat(new Cart.Item("A", "\t").personalization()).isNull();
    }

    @Test
    void settingZeroRemovesProduct() {
        cart.add(item("BRL"), 2);

        cart.set(item("BRL"), 0);

        assertThat(cart.isEmpty()).isTrue();
        assertThat(cart.quantityOf(item("BRL"))).isZero();
    }

    @Test
    void limitsQuantityPerLineAndNumberOfLines() {
        cart.set(item("BRL"), Cart.MAX_PER_PRODUCT);

        assertThatThrownBy(() -> cart.add(item("BRL"), 1)).isInstanceOf(IllegalArgumentException.class);
        assertThat(cart.quantityOf(item("BRL"))).isEqualTo(50);

        for (int i = 1; i < Cart.MAX_LINES; i++) {
            cart.add(new Cart.Item("BRL-IMIE", "Imię" + i), 1);
        }
        assertThat(cart.isFull()).isTrue();
        assertThatThrownBy(() -> cart.add(new Cart.Item("BRL-IMIE", "Jeszcze"), 1))
                .isInstanceOf(IllegalArgumentException.class);
        cart.add(new Cart.Item("BRL-IMIE", "Imię1"), 1);
        assertThat(cart.quantityOf(new Cart.Item("BRL-IMIE", "Imię1"))).isEqualTo(2);
    }

    @Test
    void addRequiresPositiveQuantity() {
        assertThatThrownBy(() -> cart.add(item("BRL"), 0)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void removeAndClear() {
        cart.add(item("A"), 1);
        cart.add(item("B"), 2);

        cart.remove(item("a"));
        assertThat(cart.lines()).containsOnlyKeys(item("B"));

        cart.clear();
        assertThat(cart.itemCount()).isZero();
    }

    @Test
    void linesCannotBeModifiedFromOutside() {
        cart.add(item("A"), 1);

        assertThatThrownBy(() -> cart.lines().put(item("B"), 1)).isInstanceOf(UnsupportedOperationException.class);
    }
}
