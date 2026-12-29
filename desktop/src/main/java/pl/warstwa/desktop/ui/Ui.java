package pl.warstwa.desktop.ui;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H3;
import com.vaadin.flow.component.html.Span;

/** Małe, powtarzalne elementy ekranów. Teksty zawsze jako tekst (nigdy HTML), także dane od klientów. */
public final class Ui {

    private Ui() {
    }

    /** Plakietka statusu Lumo, np. wariant „success”. */
    public static Span badge(String text, String variant) {
        Span badge = new Span(text);
        badge.getElement().getThemeList().add("badge");
        if (variant != null && !variant.isBlank()) {
            badge.getElement().getThemeList().add(variant);
        }
        return badge;
    }

    /** Wiersz „etykieta: wartość” w szczegółach. */
    public static Div row(String label, String value) {
        Span name = new Span(label);
        name.addClassName("row-label");
        Span text = new Span(value);
        text.addClassName("row-value");
        Div row = new Div(name, text);
        row.addClassName("detail-row");
        return row;
    }

    public static Div row(String label, Component value) {
        Span name = new Span(label);
        name.addClassName("row-label");
        value.addClassName("row-value");
        Div row = new Div(name, value);
        row.addClassName("detail-row");
        return row;
    }

    /** Sekcja szczegółów z nagłówkiem. */
    public static Div section(String title, Component... content) {
        Div section = new Div(new H3(title));
        section.addClassName("detail-section");
        section.add(content);
        return section;
    }

    /** Wyróżniona ramka, np. z ostrzeżeniem dla operatora. */
    public static Div callout(String text, String variant) {
        Div callout = new Div(new Span(text));
        callout.addClassNames("callout", variant);
        return callout;
    }
}
