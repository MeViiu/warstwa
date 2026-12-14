package pl.warstwa.api.infrastructure.persistence;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import pl.warstwa.api.domain.notification.EmailMessage;
import pl.warstwa.api.domain.notification.EmailStatus;

import java.util.List;

public interface EmailMessageRepository extends JpaRepository<EmailMessage, Long> {

    List<EmailMessage> findByStatusOrderByIdAsc(EmailStatus status, Pageable page);

    List<EmailMessage> findAllByOrderByIdDesc(Pageable page);
}
