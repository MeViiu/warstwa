package pl.warstwa.desktop;

import com.vaadin.flow.component.page.AppShellConfigurator;
import com.vaadin.flow.component.page.Meta;
import com.vaadin.flow.component.dependency.StyleSheet;
import com.vaadin.flow.theme.lumo.Lumo;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

/**
 * Aplikacja pracowni na komputer: te same dane i uprawnienia co aplikacja na telefonie, bo obie
 * rozmawiają z tym samym serwerem. Na komputerze nie zostają żadne dane: wszystko jest na serwerze.
 * Na tym etapie interfejs otwiera się w przeglądarce.
 */
@SpringBootApplication
@ConfigurationPropertiesScan
@StyleSheet(Lumo.STYLESHEET)
@StyleSheet(Lumo.UTILITY_STYLESHEET)
@StyleSheet("styles.css")
@Meta(name = "referrer", content = "no-referrer")
public class DesktopApplication implements AppShellConfigurator {

    public static void main(String[] args) {
        SpringApplication.run(DesktopApplication.class, args);
    }
}
