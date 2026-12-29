package pl.warstwa.desktop.ui;

import com.vaadin.browserless.BrowserlessTest;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.login.LoginForm;
import com.vaadin.flow.component.textfield.TextArea;
import com.vaadin.flow.router.BeforeEnterEvent;
import org.junit.jupiter.api.Test;
import pl.warstwa.desktop.api.ApiException;
import pl.warstwa.desktop.api.ApiProperties;
import pl.warstwa.desktop.platform.BrowserShell;
import pl.warstwa.desktop.api.WarstwaClient;
import pl.warstwa.desktop.api.dto.StaffDtos.LoginResult;
import pl.warstwa.desktop.api.dto.StaffDtos.ModelLink;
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
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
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
    void guardSendsStrangersToLoginAndOthersToTheirDashboard() {
        AccessGuard guard = new AccessGuard(staff);
        BeforeEnterEvent event = mock(BeforeEnterEvent.class);
        when(event.getNavigationTarget()).thenAnswer(invocation -> PrintRequestsView.class);

        when(staff.get()).thenReturn(Optional.empty());
        guard.check(event);
        verify(event).rerouteTo(LoginView.class);

        when(staff.get()).thenReturn(Optional.of(as(Role.WAREHOUSE)));
        guard.check(event);
        verify(event).rerouteTo(DashboardView.class);

        BeforeEnterEvent allowed = mock(BeforeEnterEvent.class);
        when(allowed.getNavigationTarget()).thenAnswer(invocation -> PrintRequestsView.class);
        when(staff.get()).thenReturn(Optional.of(as(Role.OPERATOR)));
        guard.check(allowed);
        verify(allowed, never()).rerouteTo(org.mockito.ArgumentMatchers.<Class<? extends com.vaadin.flow.component.Component>>any());

        BeforeEnterEvent login = mock(BeforeEnterEvent.class);
        when(login.getNavigationTarget()).thenAnswer(invocation -> LoginView.class);
        when(staff.get()).thenReturn(Optional.empty());
        guard.check(login);
        verify(login, never()).rerouteTo(org.mockito.ArgumentMatchers.<Class<? extends com.vaadin.flow.component.Component>>any());

        BeforeEnterEvent unmarked = mock(BeforeEnterEvent.class);
        when(unmarked.getNavigationTarget()).thenAnswer(invocation -> MainLayout.class);
        when(staff.get()).thenReturn(Optional.of(as(Role.OWNER)));
        guard.check(unmarked);
        verify(unmarked).rerouteTo(DashboardView.class);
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
    void printRequestShowsChosenPlateAndOpensBambuStudio() {
        when(client.printRequests()).thenReturn(List.of(printRequest(1, "NEW", 2), printRequest(2, "SHIPPED", null)));
        when(client.modelLink(1)).thenReturn(new ModelLink("/api/v1/public/model-links/abc/D-1-projekt.3mf",
                "D-1-projekt.3mf", LATER));
        PrintRequestsView view = new PrintRequestsView(client, staff, new ApiProperties("http://localhost:8080", null), new BrowserShell());
        UI.getCurrent().add(view);

        @SuppressWarnings("unchecked")
        Grid<PrintRequest> grid = find(Grid.class, view).single();
        assertThat(grid.getGenericDataView().getItems().toList()).extracting(PrintRequest::id).containsExactly(1L);
        grid.select(grid.getGenericDataView().getItem(0));

        assertThat(texts(view))
                .contains("Klient zamówił tylko: Płyta 2: Obudowa (z 3 w projekcie)");
        test(find(Button.class, view).withText("Otwórz w Bambu Studio").single()).click();
        verify(client).modelLink(1);
    }

    @Test
    void operatorSeesThumbnailOfTheChosenPlateOrAllPlates() {
        PrintRequestsView view = new PrintRequestsView(client, staff, new ApiProperties(null, null), new BrowserShell());
        UI.getCurrent().add(view);

        assertThat(printRequest(1, "NEW", 2).platesToPrint()).extracting(PlateInfo::number).containsExactly(2);
        com.vaadin.flow.component.html.Div chosen = view.plateThumbnails(printRequest(1, "NEW", 2));
        assertThat(chosen.getClassNames()).contains("single");
        assertThat(texts(chosen)).contains("Płyta 2: Obudowa · części: 1");

        com.vaadin.flow.component.html.Div all = view.plateThumbnails(printRequest(1, "NEW", null));
        assertThat(all.getClassNames()).contains("many");
        assertThat(all.getChildren().count()).isEqualTo(2);
        assertThat(view.plateThumbnails(printRequest(1, "NEW", 3))).isNull();
    }

    @Test
    void rejectingNeedsReasonForTheCustomer() {
        when(client.printRequests()).thenReturn(List.of(printRequest(1, "NEW", null)));
        when(client.changePrintStatus(anyLong(), anyString(), any())).thenReturn(printRequest(1, "REJECTED", null));
        PrintRequestsView view = new PrintRequestsView(client, staff, new ApiProperties(null, null), new BrowserShell());
        UI.getCurrent().add(view);
        @SuppressWarnings("unchecked")
        Grid<PrintRequest> grid = find(Grid.class, view).single();
        grid.select(grid.getGenericDataView().getItem(0));

        test(find(Button.class, view).withText("Odrzuć").single()).click();
        verify(client, never()).changePrintStatus(anyLong(), anyString(), any());

        find(TextArea.class, view).single().setValue("Ścianki są za cienkie");
        test(find(Button.class, view).withText("Odrzuć").single()).click();
        verify(client).changePrintStatus(1, "REJECTED", "Ścianki są za cienkie");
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

        OrdersView view = new OrdersView(client, staff, new BrowserShell());
        UI.getCurrent().add(view);
        @SuppressWarnings("unchecked")
        Grid<Order> grid = find(Grid.class, view).single();
        grid.select(order);

        assertThat(texts(view)).contains("Napis: „Zoë”").contains("angielski");
        test(find(Button.class, view).withText("Oznacz jako wysłane").single()).click();
        verify(client).changeOrderStatus(9, "SHIPPED");
        assertThat(find(Button.class, view).withText("Oznacz jako opłacone").all()).isEmpty();
    }

    @Test
    void inventorySearchMatchesNameSkuOrPlace() {
        assertThat(InventoryView.matches("", (String) null)).isTrue();
        assertThat(InventoryView.matches("brl", "Brelok", "BRL-IMIE", null)).isTrue();
        assertThat(InventoryView.matches("regał", "PLA", null, "Regał B")).isTrue();
        assertThat(InventoryView.matches("xyz", "PLA", null, "Regał B")).isFalse();
        assertThat(DashboardView.severity("CRITICAL")).isEqualTo("Pilne");
        assertThat(DashboardView.severity(null)).isEqualTo("Info");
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
