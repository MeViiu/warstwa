package pl.warstwa.desktop;

import com.vaadin.flow.component.page.AppShellConfigurator;
import com.vaadin.flow.component.page.Inline;
import com.vaadin.flow.component.page.TargetElement;
import com.vaadin.flow.server.AppShellSettings;
import com.vaadin.flow.component.page.Meta;
import com.vaadin.flow.component.dependency.StyleSheet;
import com.vaadin.flow.theme.lumo.Lumo;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

/**
 * Aplikacja pracowni na komputer: te same dane i uprawnienia co aplikacja na telefonie, bo obie
 * rozmawiają z tym samym serwerem. Na komputerze nie zostają żadne dane: wszystko jest na serwerze.
 * Zwykle startuje jako program we własnym oknie ({@code NativeLauncher}); ta klasa uruchamia sam serwer
 * interfejsu, np. gdyby pracownia chciała otwierać go w przeglądarce.
 */
@SpringBootApplication
@ConfigurationPropertiesScan
@StyleSheet(Lumo.STYLESHEET)
@StyleSheet(Lumo.UTILITY_STYLESHEET)
@StyleSheet("styles.css")
@Meta(name = "referrer", content = "no-referrer")
public class DesktopApplication implements AppShellConfigurator {

    /**
     * Uzupełnia dwie funkcje przeglądarki, których nie ma wbudowany silnik okna programu (JavaFX WebKit),
     * a których używa Vaadin. W zwykłych przeglądarkach skrypt nic nie zmienia (funkcje już są).
     */
    static final String NATIVE_COMPAT = """
            (function () {
              if (!window.visualViewport) {
                var viewport = { scale: 1, offsetTop: 0, offsetLeft: 0, pageTop: 0, pageLeft: 0,
                  addEventListener: function () {}, removeEventListener: function () {} };
                Object.defineProperty(viewport, 'width', { get: function () { return window.innerWidth; } });
                Object.defineProperty(viewport, 'height', { get: function () { return window.innerHeight; } });
                window.visualViewport = viewport;
              }
              var style = window.CSSStyleDeclaration && CSSStyleDeclaration.prototype;
              if (style && !('colorScheme' in style)) {
                Object.defineProperty(style, 'colorScheme', { configurable: true,
                  get: function () { return this.getPropertyValue('color-scheme') || ''; } });
              }
            })();
            """;

    @Override
    public void configurePage(AppShellSettings settings) {
        settings.addInlineWithContents(TargetElement.HEAD, Inline.Position.PREPEND, NATIVE_COMPAT, Inline.Wrapping.JAVASCRIPT);
    }

    public static void main(String[] args) {
        SpringApplication.run(DesktopApplication.class, args);
    }
}
