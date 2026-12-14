package pl.warstwa.api.infrastructure.persistence;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import pl.warstwa.api.domain.order.CustomerOrder;

import java.util.Optional;

public interface OrderRepository extends SoftDeletableRepository<CustomerOrder> {

    Optional<CustomerOrder> findByNumberAndDeletedAtIsNull(String number);

    /** Blokada wiersza na czas zwrotu: drugi zwrot tego samego zamówienia czeka na koniec pierwszego. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<CustomerOrder> findForUpdateByIdAndDeletedAtIsNull(Long id);
}
