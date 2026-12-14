package pl.warstwa.api.infrastructure.persistence;

import org.springframework.data.jpa.repository.JpaRepository;
import pl.warstwa.api.domain.payment.PaymentKind;
import pl.warstwa.api.domain.payment.Refund;

import java.time.Instant;
import java.util.List;

public interface RefundRepository extends JpaRepository<Refund, Long> {

    List<Refund> findByKindAndReferenceOrderByIdDesc(PaymentKind kind, String reference);

    List<Refund> findByCreatedAtGreaterThanEqualAndCreatedAtLessThanOrderByCreatedAt(Instant from, Instant to);
}
