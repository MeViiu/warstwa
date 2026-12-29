package pl.warstwa.desktop.ui;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.checkbox.Checkbox;
import com.vaadin.flow.component.formlayout.FormLayout;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.grid.GridVariant;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.orderedlayout.FlexComponent.Alignment;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.select.Select;
import com.vaadin.flow.component.textfield.PasswordField;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import pl.warstwa.desktop.api.ManagementClient;
import pl.warstwa.desktop.api.dto.ManagementDtos.Employee;
import pl.warstwa.desktop.api.dto.ManagementDtos.EmployeeRequest;
import pl.warstwa.desktop.session.CurrentStaff;
import pl.warstwa.desktop.session.Permission;
import pl.warstwa.desktop.session.Role;
import pl.warstwa.desktop.session.Section;

import java.util.Arrays;
import java.util.Optional;

/**
 * Konta pracowników. Kierownik widzi listę, właściciel dodaje konta, zmienia role, blokuje logowanie
 * i nadaje nowe hasło (min. 12 znaków). Serwer nie pozwala odebrać uprawnień ostatniemu właścicielowi.
 */
@Route(value = "pracownicy", layout = MainLayout.class)
@PageTitle("Pracownicy – Warstwa")
@RequiresSection(Section.EMPLOYEES)
public class EmployeesView extends VerticalLayout {

    static final int MIN_PASSWORD = 12;

    private final ManagementClient client;
    private final CurrentStaff staff;
    private final boolean canEdit;
    private final Grid<Employee> grid = new Grid<>();

    public EmployeesView(ManagementClient client, CurrentStaff staff) {
        this.client = client;
        this.staff = staff;
        canEdit = staff.get().map(s -> s.may(Permission.EDIT_EMPLOYEES)).orElse(false);
        setSizeFull();
        grid.addColumn(Employee::username).setHeader("Login").setAutoWidth(true);
        grid.addColumn(Employee::fullName).setHeader("Imię i nazwisko").setFlexGrow(1);
        grid.addColumn(e -> Role.fromName(e.role()).map(Role::label).orElse(e.role())).setHeader("Rola")
                .setAutoWidth(true);
        grid.addComponentColumn(e -> Ui.badge(e.active() ? "aktywne" : "zablokowane", e.active() ? "success" : "error"))
                .setHeader("Konto").setAutoWidth(true).setFlexGrow(0);
        if (canEdit) {
            grid.addComponentColumn(e -> {
                Button edit = new Button("Edytuj", click -> edit(e));
                edit.addThemeVariants(ButtonVariant.LUMO_SMALL);
                return edit;
            }).setAutoWidth(true).setFlexGrow(0);
        }
        grid.addThemeVariants(GridVariant.LUMO_ROW_STRIPES, GridVariant.LUMO_COMPACT);
        grid.setSizeFull();
        HorizontalLayout head = new HorizontalLayout(new H2("Pracownicy"));
        head.setAlignItems(Alignment.BASELINE);
        if (canEdit) {
            Button add = new Button("Nowe konto", VaadinIcon.PLUS.create(), click -> edit(null));
            add.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
            head.add(add);
        }
        add(head, canEdit ? grid : new VerticalLayout(new Paragraph("Konta zmienia właściciel."), grid));
        reload();
    }

    void edit(Employee employee) {
        TextField username = new TextField("Login");
        username.setMaxLength(40);
        TextField fullName = new TextField("Imię i nazwisko");
        fullName.setMaxLength(120);
        Select<Role> role = new Select<>();
        role.setLabel("Rola");
        role.setItems(Arrays.asList(Role.values()));
        role.setItemLabelGenerator(Role::label);
        role.setValue(Role.SALES);
        Checkbox active = new Checkbox("Może się logować", true);
        PasswordField password = new PasswordField(employee == null ? "Hasło" : "Nowe hasło (puste = bez zmiany)");
        password.setHelperText("Co najmniej " + MIN_PASSWORD + " znaków");
        password.setMaxLength(128);
        if (employee != null) {
            username.setValue(employee.username());
            fullName.setValue(employee.fullName());
            Role.fromName(employee.role()).ifPresent(role::setValue);
            active.setValue(employee.active());
        }
        FormLayout form = new FormLayout(username, fullName, role, active, password);
        Forms.dialog(employee == null ? "Nowe konto" : "Konto: " + employee.username(), form, "Zapisz", () -> {
            Optional<String> problem = problem(username.getValue(), fullName.getValue(), password.getValue(),
                    employee == null);
            if (problem.isPresent()) {
                Feedback.error(problem.get());
                return false;
            }
            EmployeeRequest request = new EmployeeRequest(username.getValue().trim(), fullName.getValue().trim(),
                    role.getValue().name(), active.getValue(), Forms.blankToNull(password.getValue()));
            return Feedback.load(staff, () -> client.saveEmployee(employee == null ? null : employee.id(), request))
                    .map(saved -> {
                        Feedback.success("Zapisano konto " + saved.username());
                        reload();
                        return true;
                    }).orElse(false);
        });
    }

    /** Hasło jest wymagane przy nowym koncie; przy zmianie puste znaczy „bez zmiany”. */
    static Optional<String> problem(String username, String fullName, String password, boolean isNew) {
        if (username == null || username.isBlank() || fullName == null || fullName.isBlank()) {
            return Optional.of("Podaj login oraz imię i nazwisko.");
        }
        boolean empty = password == null || password.isEmpty();
        if (isNew && empty) {
            return Optional.of("Nowe konto potrzebuje hasła.");
        }
        if (!empty && password.length() < MIN_PASSWORD) {
            return Optional.of("Hasło musi mieć co najmniej " + MIN_PASSWORD + " znaków.");
        }
        return Optional.empty();
    }

    private void reload() {
        Feedback.load(staff, client::employees).ifPresent(grid::setItems);
    }
}
