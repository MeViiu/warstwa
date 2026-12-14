package pl.warstwa.api.infrastructure.persistence;


import org.springframework.data.jpa.repository.JpaRepository;

import pl.warstwa.api.domain.quote.PrintRequest;
import pl.warstwa.api.domain.quote.PrintRequestStatus;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface PrintRequestRepository extends JpaRepository<PrintRequest, Long> {

    List<PrintRequest> findByStatusNotOrderByOrderedAtDesc(PrintRequestStatus status);

    Optional<PrintRequest> findByNumber(String number);

    long countByNumberIsNotNull();

    long countByStatus(PrintRequestStatus status);

    List<PrintRequest> findByStatusAndCreatedAtBefore(PrintRequestStatus status, Instant before);
}
