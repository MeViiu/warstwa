package pl.warstwa.desktop.ui;

import pl.warstwa.desktop.session.Section;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/** Ekran należy do tej części aplikacji: bez uprawnienia pracownik trafia na pulpit. */
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.TYPE)
public @interface RequiresSection {

    Section value();
}
