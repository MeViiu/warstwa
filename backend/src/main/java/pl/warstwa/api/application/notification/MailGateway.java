package pl.warstwa.api.application.notification;

import pl.warstwa.api.domain.notification.EmailMessage;
import pl.warstwa.api.domain.notification.EmailStatus;

/** Fizyczna wysyłka jednej wiadomości. Zwraca, co się z nią stało (wysłana albo tylko zapisana w dzienniku). */
public interface MailGateway {

    EmailStatus send(EmailMessage message);
}
