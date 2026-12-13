package pl.warstwa.api.infrastructure.persistence;

import pl.warstwa.api.domain.order.CustomerOrder;

import java.util.Optional;

public interface OrderRepository extends SoftDeletableRepository<CustomerOrder> {

    Optional<CustomerOrder> findByNumberAndDeletedAtIsNull(String number);
}
