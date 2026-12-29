package pl.warstwa.desktop.ui;

import com.vaadin.browserless.BrowserlessTest;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.login.LoginForm;
import org.junit.jupiter.api.Test;
import pl.warstwa.desktop.api.ApiException;
import pl.warstwa.desktop.api.WarstwaClient;
import pl.warstwa.desktop.api.dto.StaffDtos.LoginResult;
import pl.warstwa.desktop.api.dto.StaffDtos.Order;
import pl.warstwa.desktop.api.dto.StaffDtos.OrderItem;
import pl.warstwa.desktop.api.dto.StaffDtos.PlateInfo;
import pl.warstwa.desktop.api.dto.StaffDtos.PrintRequest;
import pl.warstwa.desktop.session.CurrentStaff;
import pl.warstwa.desktop.session.Role;
import pl.warstwa.desktop.session.StaffSession;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Ekrany aplikacji na komputer bez przeglądarki (Karibu Testing), z udawanym serwerem. */
class ViewsTest extends BrowserlessTest {

    private static final Instant LATER = Instant.parse("2099-01-01T00:00:00Z");

    private final WarstwaClient client = mock(WarstwaClient.class);
    private final CurrentStaff staff = mock(CurrentStaff.class);

    private static StaffSession as(Role role) {
        return new StaffSession("t", LATER, "anna", "Anna Nowak", role);
    }

    static PrintRequest printRequest(long id, String status, Integer plate) {
        return new PrintRequest(id, "D-2611-000" + id, status, Instant.parse("2026-11-07T10:00:00Z"), "Jan Kowalski",
                "jan@example.com", null, "PARCEL_LOCKER", "WAW01M", null, "Proszę o czarny", "projekt.3mf",
                new BigDecimal("8.00"), 20, 20, 20, 12, "PLA", "STANDARD", 20, 1, null, 100, 1, null,
                new BigDecimal("14.99"), new BigDecimal("40.00"), null, "klient", null, null, null, null,
                null, null, "PL", plate, plate == null ? null : "Obudowa", 3,
                List.of(new PlateInfo(1, "Podstawki", 2, true), new PlateInfo(2, "Obudowa", 1, true),
                        new PlateInfo(3, null, 1, false)));
    }

    @Test
    void loginShowsServerMessageOrSignsIn() {
        when(client.login("anna", "zle")).thenThrow(new ApiException(401, "Nieprawidłowy login lub hasło"));
        when(client.login("anna", "dobre")).thenReturn(new LoginResult("t", LATER, "anna", "Anna", "MANAGER"));
        when(client.login("obcy", "x")).thenReturn(new LoginResult("t", LATER, "obcy", "Obcy", "ADMIN"));
        LoginView view = new LoginView(client, staff);

        view.signIn("anna", "zle");
        assertThat(find(LoginForm.class, view).single().isError()).isTrue();
        verify(staff, never()).signIn(any());

        view.signIn("obcy", "x");
        verify(staff, never()).signIn(any());

        view.signIn("anna", "dobre");
        verify(staff).signIn(new StaffSession("t", LATER, "anna", "Anna", Role.MANAGER));
    }

    @Test
    void ordersListPersonalizationAndChangeStatus() {
        Order order = new Order(9, "W-2611-0006", "Zoë", "zoe@example.com", "PAID",
                List.of(new OrderItem(1L, "Brelok z imieniem", 1, new BigDecimal("12.00"), "Zoë"),
                        new OrderItem(2L, "Doniczka", 2, new BigDecimal("34.00"), null)),
                new BigDecimal("80.00"), null, null, null, null, "EN", Instant.parse("2026-11-07T10:00:00Z"), List.of());
        when(client.orders()).thenReturn(List.of(order));
        when(client.order(9)).thenReturn(order);
        when(client.changeOrderStatus(9, "SHIPPED")).thenReturn(order);
        assertThat(OrdersView.summary(order)).isEqualTo("1 × Brelok z imieniem „Zoë”, 2 × Doniczka");

        OrdersView view = new OrdersView(client, staff);
        UI.getCurrent().add(view);
        @SuppressWarnings("unchecked")
        Grid<Order> grid = find(Grid.class, view).single();
        grid.select(order);

        assertThat(texts(view)).contains("Napis: „Zoë”").contains("angielski");
        test(find(Button.class, view).withText("Oznacz jako wysłane").single()).click();
        verify(client).changeOrderStatus(9, "SHIPPED");
        assertThat(find(Button.class, view).withText("Oznacz jako opłacone").all()).isEmpty();
    }

    private static String texts(com.vaadin.flow.component.Component root) {
        StringBuilder all = new StringBuilder();
        root.getElement().getChildren().forEach(child -> collect(child, all));
        return all.toString();
    }

    private static void collect(com.vaadin.flow.dom.Element element, StringBuilder all) {
        if (element.isTextNode()) {
            all.append(element.getText()).append(' ');
        }
        element.getChildren().forEach(child -> collect(child, all));
    }
}
