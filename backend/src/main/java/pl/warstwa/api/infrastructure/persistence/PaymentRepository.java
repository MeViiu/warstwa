package pl.warstwa.api.infrastructure.persistence;

import org.springframework.data.jpa.repository.JpaRepository;
import pl.warstwa.api.domain.payment.Payment;
import pl.warstwa.api.domain.payment.PaymentKind;
import pl.warstwa.api.domain.payment.PaymentStatus;

import java.util.Optional;

public interface PaymentRepository extends JpaRepository<Payment, Long> {

    Optional<Payment> findByPublicId(String publicId);

    Optional<Payment> findFirstByKindAndReferenceAndStatusOrderByIdDesc(PaymentKind kind, String reference,
                                                                        PaymentStatus status);

    boolean existsByKindAndReferenceAndStatus(PaymentKind kind, String reference, PaymentStatus status);
}
