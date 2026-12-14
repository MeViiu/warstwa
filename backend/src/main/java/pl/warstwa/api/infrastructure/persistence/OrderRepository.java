package pl.warstwa.api.infrastructure.persistence;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import pl.warstwa.api.domain.order.CustomerOrder;
import pl.warstwa.api.domain.order.OrderStatus;
import pl.warstwa.api.domain.order.OrderStatusChange;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface OrderRepository extends SoftDeletableRepository<CustomerOrder> {

    Optional<CustomerOrder> findByNumberAndDeletedAtIsNull(String number);

    /** Blokada wiersza na czas zwrotu: drugi zwrot tego samego zamówienia czeka na koniec pierwszego. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<CustomerOrder> findForUpdateByIdAndDeletedAtIsNull(Long id);

    /** Wpisy historii „opłacone” z danego okresu, razem z zamówieniami (do raportu sprzedaży). */
    @Query("""
            select change from OrderStatusChange change join fetch change.order o
            where change.toStatus = :status and change.createdAt >= :from and change.createdAt < :to
              and o.deletedAt is null
            order by change.createdAt""")
    List<OrderStatusChange> findStatusChanges(@Param("status") OrderStatus status, @Param("from") Instant from,
                                              @Param("to") Instant to);
}
