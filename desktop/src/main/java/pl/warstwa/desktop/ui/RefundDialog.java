package pl.warstwa.desktop.ui;

import com.vaadin.flow.component.checkbox.Checkbox;
import com.vaadin.flow.component.formlayout.FormLayout;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.textfield.BigDecimalField;
import com.vaadin.flow.component.textfield.TextArea;
import pl.warstwa.desktop.api.dto.StaffDtos.RefundRequest;
import pl.warstwa.desktop.ui.format.Formats;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.function.Predicate;

/**
 * Zwrot pieniędzy klientowi (zamówienie albo zlecenie druku). Przy płatności online pieniądze wracają
 * przez operatora płatności; przy ręcznej serwer tylko zapisuje zwrot. Kwota nie może przekroczyć tego,
 * co jeszcze można zwrócić.
 */
public final class RefundDialog {

    static final int MAX_REASON = 300;

    private RefundDialog() {
    }

    /**
     * @param cancelLabel tekst pola „anuluj przy okazji” albo null, gdy anulowanie nie jest już możliwe
     * @param send        wysyła zwrot; {@code true}, gdy się udał
     */
    public static void open(String title, BigDecimal refundable, String cancelLabel, Predicate<RefundRequest> send) {
        BigDecimalField amount = Forms.decimal("Kwota zwrotu", refundable, "zł");
        amount.setHelperText("Najwyżej " + Formats.money(refundable));
        TextArea reason = new TextArea("Powód (zobaczy go klient w mailu)");
        reason.setMaxLength(MAX_REASON);
        Checkbox cancel = new Checkbox(cancelLabel == null ? "" : cancelLabel);
        cancel.setVisible(cancelLabel != null);
        Paragraph warning = new Paragraph("Zwrotu nie da się cofnąć.");
        FormLayout form = new FormLayout(warning, amount, reason, cancel);
        form.setColspan(warning, 2);
        form.setColspan(reason, 2);
        Forms.dialog(title, form, "Zwróć pieniądze", () -> {
            Optional<String> problem = problem(amount.getValue(), refundable, reason.getValue());
            if (problem.isPresent()) {
                Feedback.error(problem.get());
                return false;
            }
            return send.test(new RefundRequest(amount.getValue(), reason.getValue().trim(),
                    cancelLabel != null && cancel.getValue()));
        });
    }

    /** Sekcja „Zwroty” w szczegółach: historia zwrotów i przycisk dla kierownictwa, gdy jest co zwracać. */
    public static com.vaadin.flow.component.html.Div section(java.util.List<pl.warstwa.desktop.api.dto.StaffDtos.Refund> refunds,
                                                            BigDecimal refundable, boolean canRefund, Runnable refund) {
        com.vaadin.flow.component.html.Div section = Ui.section("Zwroty");
        if (refunds.isEmpty()) {
            section.add(new Paragraph("Bez zwrotów."));
        }
        for (var r : refunds) {
            section.add(Ui.row(Formats.dateTime(r.createdAt()), Formats.money(r.amount()) + " · "
                    + (r.online() ? "online" : "ręcznie") + (r.cancelled() ? " · z anulowaniem" : "") + " · "
                    + Formats.text(r.createdBy()) + " · " + Formats.text(r.reason())));
        }
        if (canRefund && refundable != null && refundable.signum() > 0) {
            com.vaadin.flow.component.button.Button button = new com.vaadin.flow.component.button.Button(
                    "Zwróć pieniądze (do " + Formats.money(refundable) + ")", click -> refund.run());
            button.addThemeVariants(com.vaadin.flow.component.button.ButtonVariant.LUMO_ERROR);
            section.add(button);
        }
        return section;
    }

    static Optional<String> problem(BigDecimal amount, BigDecimal refundable, String reason) {
        if (amount == null || amount.signum() <= 0) {
            return Optional.of("Podaj kwotę zwrotu większą od zera.");
        }
        if (amount.scale() > 2 && amount.stripTrailingZeros().scale() > 2) {
            return Optional.of("Kwota może mieć najwyżej dwa miejsca po przecinku.");
        }
        if (refundable != null && amount.compareTo(refundable) > 0) {
            return Optional.of("Można zwrócić najwyżej " + Formats.money(refundable) + ".");
        }
        if (reason == null || reason.isBlank()) {
            return Optional.of("Podaj powód zwrotu.");
        }
        return Optional.empty();
    }
}
