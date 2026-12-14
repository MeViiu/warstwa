package pl.warstwa.api.domain.quote;

import org.junit.jupiter.api.Test;
import pl.warstwa.api.domain.common.CustomerLanguage;
import pl.warstwa.api.domain.common.InvalidOperationException;
import pl.warstwa.api.domain.inventory.FilamentMaterial;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PrintRequestTest {

    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-11-05T10:00:00Z"), ZoneOffset.UTC);
    private final QuoteCalculator calculator = new QuoteCalculator();
    private final QuoteOptions options = new QuoteOptions(FilamentMaterial.PETG, PrintQuality.STANDARD, 20, 1, "czarny", 100);

    private PrintRequest draft() {
        return new PrintRequest("token", "../../tajne/Model<1>.stl", new byte[]{1, 2, 3}, TestModels.cube(50), options,
                calculator.quote(TestModels.cube(50), options, PricingValues.defaults()));
    }

    private static CustomerDetails locker(String code) {
        return new CustomerDetails(" Anna Nowak ", "anna@example.com", null, ShippingMethod.PARCEL_LOCKER, code, null, null, null);
    }

    @Test
    void draftCanBeRequotedUntilOrdered() {
        PrintRequest request = draft();
        QuoteOptions three = new QuoteOptions(FilamentMaterial.PETG, PrintQuality.STANDARD, 20, 3, null, 100);

        request.requote(three, calculator.quote(TestModels.cube(50), three, PricingValues.defaults()));
        request.order("D-2611-0001", "ABCD2345", locker("waw01m"), new BigDecimal("14.99"), CLOCK);

        assertThat(request.options().quantity()).isEqualTo(3);
        assertThat(request.getStatus()).isEqualTo(PrintRequestStatus.NEW);
        assertThat(request.getLockerCode()).isEqualTo("WAW01M");
        assertThat(request.getCustomerName()).isEqualTo("Anna Nowak");
        assertThat(request.total()).isEqualByComparingTo(request.getQuote().price().add(new BigDecimal("14.99")));
        assertThatThrownBy(() -> request.requote(options, request.getQuote())).isInstanceOf(InvalidOperationException.class);
        assertThatThrownBy(() -> request.order("D-2", "X", locker("WAW01M"), BigDecimal.ZERO, CLOCK))
                .isInstanceOf(InvalidOperationException.class);
    }

    @Test
    void staffMovesOrderThroughProductionAndMustExplainRejection() {
        PrintRequest request = draft();
        assertThatThrownBy(() -> request.changeStatus(PrintRequestStatus.ACCEPTED, "kierownik", null, CLOCK))
                .hasMessageContaining("nie została jeszcze zamówiona");
        request.order("D-2611-0001", "ABCD2345", locker("WAW01M"), BigDecimal.ZERO, CLOCK);

        assertThatThrownBy(() -> request.changeStatus(PrintRequestStatus.REJECTED, "kierownik", " ", CLOCK))
                .hasMessageContaining("powód");
        assertThatThrownBy(() -> request.changeStatus(PrintRequestStatus.SHIPPED, "kierownik", null, CLOCK))
                .isInstanceOf(InvalidOperationException.class);
        request.changeStatus(PrintRequestStatus.ACCEPTED, "kierownik", "Drukujemy jutro", CLOCK);
        request.changeStatus(PrintRequestStatus.PRINTING, "operator", null, CLOCK);
        request.changeStatus(PrintRequestStatus.SHIPPED, "operator", null, CLOCK);

        assertThat(request.getStatus()).isEqualTo(PrintRequestStatus.SHIPPED);
        assertThat(request.getStatusChangedBy()).isEqualTo("operator");
        assertThat(request.getStaffNote()).isEqualTo("Drukujemy jutro");
    }

    @Test
    void fileNameIsSafeToDisplay() {
        assertThat(draft().getFileName()).isEqualTo("Model_1_.stl");
        assertThat(PrintRequest.safeFileName(null)).isEqualTo("model.stl");
        assertThat(PrintRequest.safeFileName("C:\\Users\\x\\figurka smoka.stl")).isEqualTo("figurka smoka.stl");
        assertThat(PrintRequest.safeFileName("a".repeat(200) + ".stl")).hasSize(120).endsWith(".stl");
    }

    @Test
    void customerDetailsDependOnShippingMethod() {
        assertThatThrownBy(() -> locker("12345")).hasMessageContaining("paczkomatu");
        assertThatThrownBy(() -> new CustomerDetails("Anna", "anna@example.com", null, ShippingMethod.COURIER, null,
                "krótki", null, null)).hasMessageContaining("adres");
        assertThatThrownBy(() -> new CustomerDetails("Anna", "zły adres", null, ShippingMethod.PICKUP, null, null, null, null))
                .hasMessageContaining("e-mail");
        assertThatThrownBy(() -> new CustomerDetails("Anna", "anna@example.com", "<b>", ShippingMethod.PICKUP, null, null,
                null, null)).hasMessageContaining("telefonu");
        assertThatThrownBy(() -> new CustomerDetails(" ", "anna@example.com", null, ShippingMethod.PICKUP, null, null, null, null))
                .hasMessageContaining("imię");
        CustomerDetails courier = new CustomerDetails("Anna", "anna@example.com", "+48 600 100 200",
                ShippingMethod.COURIER, "WAW01M", "ul. Długa 5, 00-001 Warszawa", null, CustomerLanguage.EN);
        assertThat(courier.lockerCode()).isNull();
        assertThat(courier.address()).isEqualTo("ul. Długa 5, 00-001 Warszawa");
        assertThat(courier.language()).isEqualTo(CustomerLanguage.EN);
        assertThat(locker("WAW01M").language()).as("bez języka: polski").isEqualTo(CustomerLanguage.PL);
    }
}
