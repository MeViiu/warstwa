package pl.warstwa.desktop.ui;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.applayout.AppLayout;
import com.vaadin.flow.component.applayout.DrawerToggle;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.sidenav.SideNav;
import com.vaadin.flow.component.sidenav.SideNavItem;
import com.vaadin.flow.router.AfterNavigationEvent;
import com.vaadin.flow.router.AfterNavigationObserver;
import com.vaadin.flow.theme.lumo.Lumo;
import pl.warstwa.desktop.session.CurrentStaff;
import pl.warstwa.desktop.session.StaffSession;

/** Ramka aplikacji: menu z częściami, które widzi rola pracownika, jego nazwisko i wylogowanie. */
public class MainLayout extends AppLayout implements AfterNavigationObserver {

    private final CurrentStaff staff;
    private final SideNav nav = new SideNav();
    private final Span who = new Span();

    public MainLayout(CurrentStaff staff) {
        this.staff = staff;
        H1 title = new H1("Warstwa");
        title.addClassName("app-title");
        Button theme = new Button(VaadinIcon.ADJUST.create(), click -> toggleTheme());
        theme.addThemeVariants(ButtonVariant.LUMO_TERTIARY);
        theme.setAriaLabel("Jasny / ciemny wygląd");
        theme.setTooltipText("Jasny / ciemny wygląd");
        Button logout = new Button("Wyloguj", VaadinIcon.SIGN_OUT.create(), click -> signOut());
        logout.addThemeVariants(ButtonVariant.LUMO_TERTIARY);
        who.addClassName("who");
        HorizontalLayout bar = new HorizontalLayout(new DrawerToggle(), title, new Div(), who, theme, logout);
        bar.addClassName("top-bar");
        bar.setWidthFull();
        bar.setAlignItems(FlexComponent.Alignment.CENTER);
        bar.expand(bar.getComponentAt(2));
        addToNavbar(bar);
        addToDrawer(nav);
        setPrimarySection(AppLayout.Section.DRAWER);
    }

    @Override
    public void afterNavigation(AfterNavigationEvent event) {
        staff.get().ifPresent(this::showFor);
    }

    private void showFor(StaffSession current) {
        who.setText(current.fullName() + " · " + current.role().label());
        nav.removeAll();
        nav.addItem(group(current, "Codzienna praca",
                entry(pl.warstwa.desktop.session.Section.DASHBOARD, "Pulpit", DashboardView.class, VaadinIcon.DASHBOARD),
                entry(pl.warstwa.desktop.session.Section.ORDERS, "Zamówienia", OrdersView.class, VaadinIcon.CART),
                entry(pl.warstwa.desktop.session.Section.PRINT_REQUESTS, "Zlecenia druku", PrintRequestsView.class, VaadinIcon.PRINT),
                entry(pl.warstwa.desktop.session.Section.PRINTERS, "Drukarki", PrintersView.class, VaadinIcon.CUBES),
                entry(pl.warstwa.desktop.session.Section.PRODUCTION, "Produkcja", ProductionView.class, VaadinIcon.FACTORY)));
        nav.addItem(group(current, "Magazyn i zakupy",
                entry(pl.warstwa.desktop.session.Section.INVENTORY, "Magazyn", InventoryView.class, VaadinIcon.STOCK),
                entry(pl.warstwa.desktop.session.Section.PURCHASING, "Dostawy", PurchasingView.class, VaadinIcon.TRUCK),
                entry(pl.warstwa.desktop.session.Section.TRASH, "Kosz", TrashView.class, VaadinIcon.TRASH)));
        nav.addItem(group(current, "Sprzedaż i ustawienia",
                entry(pl.warstwa.desktop.session.Section.REPORTS, "Raporty sprzedaży", ReportsView.class, VaadinIcon.CHART),
                entry(pl.warstwa.desktop.session.Section.DISCOUNTS, "Kody rabatowe", DiscountsView.class, VaadinIcon.TAGS),
                entry(pl.warstwa.desktop.session.Section.PRICING, "Cennik druku", PricingView.class, VaadinIcon.CALC),
                entry(pl.warstwa.desktop.session.Section.EMAILS, "Maile do klientów", EmailsView.class, VaadinIcon.ENVELOPE),
                entry(pl.warstwa.desktop.session.Section.EMPLOYEES, "Pracownicy", EmployeesView.class, VaadinIcon.USERS)));
    }

    private record Entry(pl.warstwa.desktop.session.Section area, String label, Class<? extends Component> view, VaadinIcon icon) {
    }

    private static Entry entry(pl.warstwa.desktop.session.Section area, String label, Class<? extends Component> view, VaadinIcon icon) {
        return new Entry(area, label, view, icon);
    }

    /** Grupa menu z pozycjami, które rola widzi; pusta grupa nie pojawia się wcale. */
    private static SideNavItem[] group(StaffSession current, String title, Entry... entries) {
        java.util.List<SideNavItem> items = new java.util.ArrayList<>();
        for (Entry entry : entries) {
            if (current.can(entry.area())) {
                items.add(new SideNavItem(entry.label(), entry.view(), entry.icon().create()));
            }
        }
        if (items.isEmpty()) {
            return new SideNavItem[0];
        }
        SideNavItem header = new SideNavItem(title);
        header.addClassName("nav-group");
        header.setExpanded(true);
        items.forEach(header::addItem);
        return new SideNavItem[]{header};
    }

    private void toggleTheme() {
        getUI().ifPresent(ui -> {
            var themes = ui.getElement().getThemeList();
            if (themes.contains(Lumo.DARK)) {
                themes.remove(Lumo.DARK);
            } else {
                themes.add(Lumo.DARK);
            }
        });
    }

    private void signOut() {
        staff.signOut();
        getUI().ifPresent(ui -> ui.getPage().setLocation("login"));
    }
}
