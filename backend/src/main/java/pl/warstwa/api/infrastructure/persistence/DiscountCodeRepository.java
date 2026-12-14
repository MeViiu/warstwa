package pl.warstwa.api.infrastructure.persistence;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import pl.warstwa.api.domain.discount.DiscountCode;

import java.util.Optional;

public interface DiscountCodeRepository extends SoftDeletableRepository<DiscountCode> {

    Optional<DiscountCode> findByCodeAndDeletedAtIsNull(String code);

    /** Blokada wiersza przy użyciu kodu: dwa równoczesne zamówienia nie przekroczą limitu użyć. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<DiscountCode> findForUpdateByCodeAndDeletedAtIsNull(String code);

    boolean existsByCode(String code);
}
