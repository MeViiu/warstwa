package pl.warstwa.desktop.ui;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.textfield.BigDecimalField;
import com.vaadin.flow.component.textfield.IntegerField;
import com.vaadin.flow.component.textfield.TextField;

import java.math.BigDecimal;
import java.util.function.BooleanSupplier;

/**
 * Okna formularzy i potwierdzeń. Zapis zamyka okno tylko wtedy, gdy się udał, więc po błędzie
 * (np. odrzuceniu przez serwer) pracownik poprawia dane bez wpisywania ich od nowa.
 */
public final class Forms {

    private Forms() {
    }

    /** Okno z treścią i przyciskami „Anuluj” / {@code saveLabel}. */
    public static Dialog dialog(String title, Component content, String saveLabel, BooleanSupplier save) {
        Dialog dialog = new Dialog();
        dialog.setHeaderTitle(title);
        dialog.add(content);
        dialog.setWidth("min(44rem, 95vw)");
        Button cancel = new Button("Anuluj", click -> dialog.close());
        Button ok = new Button(saveLabel, click -> {
            if (save.getAsBoolean()) {
                dialog.close();
            }
        });
        ok.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        dialog.getFooter().add(cancel, ok);
        dialog.open();
        return dialog;
    }

    /** Pytanie przed nieodwracalnym albo ważnym działaniem. */
    public static Dialog confirm(String title, String question, String actionLabel, boolean danger, Runnable action) {
        Dialog dialog = new Dialog();
        dialog.setHeaderTitle(title);
        dialog.add(new Paragraph(question));
        dialog.setWidth("min(30rem, 95vw)");
        Button cancel = new Button("Anuluj", click -> dialog.close());
        Button ok = new Button(actionLabel, click -> {
            dialog.close();
            action.run();
        });
        ok.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        if (danger) {
            ok.addThemeVariants(ButtonVariant.LUMO_ERROR);
        }
        dialog.getFooter().add(cancel, ok);
        dialog.open();
        return dialog;
    }

    public static TextField text(String label, int maxLength, String value) {
        TextField field = new TextField(label);
        field.setMaxLength(maxLength);
        field.setValue(value == null ? "" : value);
        field.setWidthFull();
        return field;
    }

    public static BigDecimalField decimal(String label, BigDecimal value, String suffix) {
        BigDecimalField field = new BigDecimalField(label);
        field.setValue(value);
        field.setWidthFull();
        if (suffix != null) {
            field.setSuffixComponent(new com.vaadin.flow.component.html.Span(suffix));
        }
        return field;
    }

    public static IntegerField integer(String label, Integer value, int min, int max) {
        IntegerField field = new IntegerField(label);
        field.setMin(min);
        field.setMax(max);
        field.setStepButtonsVisible(true);
        field.setValue(value);
        field.setWidthFull();
        return field;
    }

    /** Pusty tekst jako null (serwer rozróżnia „brak” od pustego napisu). */
    public static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
