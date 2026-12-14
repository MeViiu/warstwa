package pl.warstwa.api.application;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import pl.warstwa.api.application.notification.CustomerNotifications;
import pl.warstwa.api.domain.common.CustomerLanguage;
import pl.warstwa.api.domain.inventory.FilamentMaterial;
import pl.warstwa.api.domain.inventory.Product;
import pl.warstwa.api.domain.notification.EmailMessage;
import pl.warstwa.api.domain.order.CustomerOrder;
import pl.warstwa.api.domain.order.OrderStatus;
import pl.warstwa.api.domain.quote.CustomerDetails;
import pl.warstwa.api.domain.quote.PricingValues;
import pl.warstwa.api.domain.quote.PrintQuality;
import pl.warstwa.api.domain.quote.PrintRequest;
import pl.warstwa.api.domain.quote.PrintRequestStatus;
import pl.warstwa.api.domain.quote.QuoteCalculator;
import pl.warstwa.api.domain.quote.QuoteOptions;
import pl.warstwa.api.domain.quote.ShippingMethod;
import pl.warstwa.api.domain.quote.TestModels;
import pl.warstwa.api.infrastructure.persistence.EmailMessageRepository;
import pl.warstwa.api.infrastructure.security.ShopProperties;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

/** Maile do klienta w języku zamówienia: teksty, kwoty, nazwy produktów, napisy i link do śledzenia. */
class CustomerNotificationsTest {

    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-11-06T10:00:00Z"), ZoneOffset.UTC);

    private final EmailMessageRepository outbox = mock(EmailMessageRepository.class);
    private final CustomerNotifications notifications =
            new CustomerNotifications(outbox, new ShopProperties("klucz", "https://sklep.example.com/"));

    private EmailMessage sent() {
        ArgumentCaptor<EmailMessage> captor = ArgumentCaptor.forClass(EmailMessage.class);
        verify(outbox).save(captor.capture());
        return captor.getValue();
    }

    private static CustomerOrder order(CustomerLanguage language) {
        Product keyring = new Product("BRL-IMIE", "Brelok z imieniem", new BigDecimal("1234.50"), BigDecimal.TEN,
                BigDecimal.ONE, null);
        keyring.changeEnglishName("Name Keyring");
        Product planter = new Product("DON", "Doniczka", new BigDecimal("39.00"), BigDecimal.TEN, BigDecimal.ONE, null);
        CustomerOrder order = new CustomerOrder("W-2611-0007", "Anna", "anna@example.com", "sklep WWW");
        order.useLanguage(language);
        order.addItem(keyring, 1);
        order.addItem(planter, 2);
        order.applyDiscount("JESIEN-15", new BigDecimal("10.00"));
        return order;
    }

    private static PrintRequest printRequest(CustomerLanguage language) {
        QuoteOptions options = new QuoteOptions(FilamentMaterial.PLA, PrintQuality.STANDARD, 20, 1, null, 100);
        PrintRequest request = new PrintRequest("token", "smok.stl", new byte[]{1}, TestModels.cube(20), options,
                new QuoteCalculator().quote(TestModels.cube(20), options, PricingValues.defaults()));
        request.order("D-2611-0003", "ABCD2345", new CustomerDetails("Anna", "anna@example.com", null,
                ShippingMethod.PICKUP, null, null, null, language), BigDecimal.ZERO, CLOCK);
        return request;
    }

    @Test
    void polishOrderMailIsTheDefault() {
        notifications.orderPlaced(order(null));

        EmailMessage mail = sent();
        assertThat(mail.getSubject()).isEqualTo("Zamówienie W-2611-0007 przyjęte");
        assertThat(mail.getBody())
                .startsWith("Dzień dobry Anna,\n\ndziękujemy za zamówienie W-2611-0007.")
                .contains("- 1 × Brelok z imieniem (1 234,50 zł)\n- 2 × Doniczka (39,00 zł)\n")
                .contains("Rabat (JESIEN-15): -10,00 zł")
                .contains("Razem: 1 302,50 zł")
                .endsWith("Pozdrawiamy,\nPracownia Warstwa");
    }

    @Test
    void englishOrderMailUsesEnglishNamesAndPrices() {
        notifications.orderPlaced(order(CustomerLanguage.EN));

        EmailMessage mail = sent();
        assertThat(mail.getSubject()).isEqualTo("Order W-2611-0007 received");
        assertThat(mail.getBody())
                .startsWith("Hello Anna,\n\nthank you for your order W-2611-0007.")
                .contains("- 1 × Name Keyring (PLN 1,234.50)\n- 2 × Doniczka (PLN 39.00)")
                .contains("Discount (JESIEN-15): -PLN 10.00")
                .contains("Total: PLN 1,302.50")
                .endsWith("Kind regards,\nWarstwa print studio");
    }

    @Test
    void statusMailIsSentOnlyForNewsWorthTelling() {
        CustomerOrder order = order(CustomerLanguage.EN);
        notifications.orderStatusChanged(order);
        verify(outbox, never()).save(org.mockito.ArgumentMatchers.any());

        order.changeStatus(OrderStatus.CANCELLED, "kierownik");
        notifications.orderStatusChanged(order);

        assertThat(sent().getBody()).contains("Your order has been cancelled.");
    }

    @Test
    void printMailsLinkToTrackingPageInCustomersLanguage() {
        PrintRequest request = printRequest(CustomerLanguage.EN);
        request.changeStatus(PrintRequestStatus.REJECTED, "kierownik", "Model ma dziury", CLOCK);

        notifications.printStatusChanged(request);

        EmailMessage mail = sent();
        assertThat(mail.getSubject()).isEqualTo("Print request D-2611-0003: rejected");
        assertThat(mail.getBody())
                .contains("Unfortunately we cannot take on this request.\n\nMessage from the studio: Model ma dziury")
                .contains("Check the status at https://sklep.example.com/en/track\nRequest number: D-2611-0003\nCode: ABCD2345");
    }

    @Test
    void polishPrintMailKeepsPolishLink() {
        notifications.printOrdered(printRequest(CustomerLanguage.PL));

        EmailMessage mail = sent();
        assertThat(mail.getSubject()).isEqualTo("Zlecenie druku D-2611-0003 przyjęte");
        assertThat(mail.getBody()).contains("dziękujemy za zlecenie druku pliku smok.stl.")
                .contains("https://sklep.example.com/pl/track");
    }
}
