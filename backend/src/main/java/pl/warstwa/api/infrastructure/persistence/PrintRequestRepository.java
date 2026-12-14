package pl.warstwa.api.infrastructure.persistence;


import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

import pl.warstwa.api.domain.quote.PrintRequest;
import pl.warstwa.api.domain.quote.PrintRequestStatus;

import java.time.Instant;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface PrintRequestRepository extends JpaRepository<PrintRequest, Long> {

    List<PrintRequest> findByStatusNotOrderByOrderedAtDesc(PrintRequestStatus status);

    Optional<PrintRequest> findByNumber(String number);

    /** Blokada wiersza na czas zwrotu. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<PrintRequest> findForUpdateById(Long id);

    List<PrintRequest> findByPaidAtGreaterThanEqualAndPaidAtLessThanOrderByPaidAt(Instant from, Instant to);

    long countByNumberIsNotNull();

    long countByStatus(PrintRequestStatus status);

    List<PrintRequest> findByStatusAndCreatedAtBefore(PrintRequestStatus status, Instant before);
}
