package pl.warstwa.api.domain.inventory;

import org.junit.jupiter.api.Test;
import pl.warstwa.api.domain.common.InvalidOperationException;
import pl.warstwa.api.domain.order.CustomerOrder;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Tekst klienta na produkcie: co przyjmujemy, ile kosztuje i kiedy odmawiamy. */
class PersonalizationTest {

    private static final Personalization NAME =
            new Personalization(" Imię na breloku ", "", 8, true, new BigDecimal("3.50"));
    private static final Personalization OPTIONAL =
            new Personalization("Napis", "Text", 20, false, BigDecimal.ZERO);

    @Test
    void textIsTrimmedAndSpacesAreCollapsed() {
        assertThat(NAME.accept("  Zoë   Ania ")).isEqualTo("Zoë Ania");
        assertThat(NAME.accept("Łucja-2!")).isEqualTo("Łucja-2!");
        assertThat(OPTIONAL.accept("Kasia & Tomek (2026)")).isEqualTo("Kasia & Tomek (2026)");
        assertThat(OPTIONAL.accept("   ")).as("bez napisu").isNull();
        assertThat(OPTIONAL.accept(null)).isNull();
        assertThat(NAME.label()).isEqualTo("Imię na breloku");
        assertThat(NAME.labelEn()).as("puste: sklep pokaże polskie").isNull();
    }

    @Test
    void lengthCountsCharactersNotBytes() {
        assertThat(NAME.accept("Źdźbłoąę")).hasSize(8);
        assertThatThrownBy(() -> NAME.accept("Aleksandra"))
                .isInstanceOf(InvalidOperationException.class)
                .hasMessage("Tekst personalizacji może mieć najwyżej 8 znaków");
    }

    @Test
    void requiredTextMustBeGiven() {
        assertThatThrownBy(() -> NAME.accept(" "))
                .hasMessage("Wpisz tekst personalizacji: Imię na breloku");
    }

    @Test
    void emojiControlCharactersAndMarkupAreRejected() {
        for (String text : new String[]{"Ania 😀", "Ania\u0000", "<b>Ania", "Ania{0}", "Ania‮"}) {
            assertThatThrownBy(() -> OPTIONAL.accept(text)).as(text).hasMessageStartingWith("Tekst personalizacji może zawierać");
        }
    }

    @Test
    void productWithoutPersonalizationRefusesText() {
        assertThat(Personalization.NONE.enabled()).isFalse();
        assertThat(Personalization.NONE.accept(" ")).isNull();
        assertThatThrownBy(() -> Personalization.NONE.accept("Ania"))
                .hasMessage("Tego produktu nie da się spersonalizować");
    }

    @Test
    void surchargeIsAddedOnlyWhenThereIsText() {
        BigDecimal base = new BigDecimal("12.00");

        assertThat(NAME.unitPrice(base, "Ania")).isEqualByComparingTo("15.50");
        assertThat(NAME.unitPrice(base, null)).isEqualByComparingTo("12.00");
    }

    @Test
    void disabledOptionForgetsItsSettings() {
        Personalization off = new Personalization("Napis", "Text", 0, true, BigDecimal.TEN);

        assertThat(off).isEqualTo(Personalization.NONE);
    }

    @Test
    void settingsAreChecked() {
        assertThatThrownBy(() -> new Personalization("Napis", null, 41, false, null)).hasMessageContaining("od 1 do 40");
        assertThatThrownBy(() -> new Personalization("Napis", null, -1, false, null)).hasMessageContaining("od 1 do 40");
        assertThatThrownBy(() -> new Personalization(" ", null, 10, false, null)).hasMessageContaining("pytanie");
        assertThatThrownBy(() -> new Personalization("Napis", "x".repeat(61), 10, false, null))
                .hasMessageContaining("pytanie");
        assertThatThrownBy(() -> new Personalization("Napis", null, 10, false, new BigDecimal("-1")))
                .hasMessageContaining("Dopłata");
        assertThatThrownBy(() -> new Personalization("Napis", null, 10, false, new BigDecimal("0.005")))
                .hasMessageContaining("Dopłata");
        assertThatThrownBy(() -> new Personalization("Napis", null, 10, false, new BigDecimal("1000.01")))
                .hasMessageContaining("Dopłata");
        assertThat(new Personalization("Napis", null, 40, false, null).surcharge()).isEqualByComparingTo("0");
        assertThat(new Personalization("x".repeat(60), null, 1, false, new BigDecimal("1000")).enabled()).isTrue();
    }

    @Test
    void productKeepsItsPersonalizationAndOrderUsesIt() {
        Product keyring = new Product("BRL-IMIE", "Brelok", new BigDecimal("12.00"), BigDecimal.TEN, BigDecimal.ONE, null);
        assertThat(keyring.personalization()).isEqualTo(Personalization.NONE);
        keyring.changePersonalization(NAME);
        assertThat(keyring.personalization()).isEqualTo(NAME);

        CustomerOrder order = new CustomerOrder("W-1", "Anna", "anna@example.com", "test");
        order.addItem(keyring, 2, " Ania ");

        assertThat(order.getItems().get(0).getPersonalization()).isEqualTo("Ania");
        assertThat(order.getItems().get(0).getUnitPrice()).isEqualByComparingTo("15.50");
        assertThat(order.total()).isEqualByComparingTo("31.00");
        assertThat(keyring.getQuantity()).isEqualByComparingTo("8");
    }

    @Test
    void rejectedTextDoesNotTakeStock() {
        Product keyring = new Product("BRL-IMIE", "Brelok", new BigDecimal("12.00"), BigDecimal.TEN, BigDecimal.ONE, null);
        keyring.changePersonalization(NAME);
        CustomerOrder order = new CustomerOrder("W-1", "Anna", "anna@example.com", "test");

        assertThatThrownBy(() -> order.addItem(keyring, 2, null)).isInstanceOf(InvalidOperationException.class);

        assertThat(keyring.getQuantity()).isEqualByComparingTo("10");
        assertThat(order.getItems()).isEmpty();
    }
}
