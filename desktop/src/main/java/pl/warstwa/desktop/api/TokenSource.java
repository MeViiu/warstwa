package pl.warstwa.desktop.api;

import java.util.Optional;

/** Skąd klient API bierze token zalogowanego pracownika (w aplikacji: z jego sesji). */
@FunctionalInterface
public interface TokenSource {

    Optional<String> token();
}
