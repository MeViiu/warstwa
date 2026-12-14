package pl.warstwa.api.domain.notification;

/** Los wiadomości w skrzynce nadawczej. */
public enum EmailStatus {
    /** Czeka na wysłanie (wysyłka idzie w tle, co kilkadziesiąt sekund). */
    PENDING,
    SENT,
    /** Serwer pocztowy nie jest skonfigurowany (np. praca lokalna): treść trafiła tylko do dziennika serwera. */
    LOGGED,
    /** Po kilku nieudanych próbach przestajemy wysyłać; pracownik widzi błąd w aplikacji. */
    FAILED
}
