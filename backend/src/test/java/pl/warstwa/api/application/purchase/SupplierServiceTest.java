package pl.warstwa.api.application.purchase;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import pl.warstwa.api.domain.common.InvalidOperationException;
import pl.warstwa.api.domain.purchase.Supplier;
import pl.warstwa.api.infrastructure.persistence.PurchaseOrderRepository;
import pl.warstwa.api.infrastructure.persistence.SupplierRepository;

import java.time.Clock;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SupplierServiceTest {

    @Mock
    private SupplierRepository repository;
    @Mock
    private PurchaseOrderRepository purchaseOrders;

    private SupplierService service() {
        return new SupplierService(repository, purchaseOrders, Clock.systemUTC());
    }

    @Test
    void createSavesSupplier() {
        when(repository.save(any(Supplier.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Supplier supplier = service().create(new SupplierCommand("Filamenty SA", "biuro@example.com", null, null));

        assertThat(supplier.getName()).isEqualTo("Filamenty SA");
        assertThat(supplier.getEmail()).isEqualTo("biuro@example.com");
    }

    @Test
    void updateChangesDetails() {
        Supplier supplier = new Supplier("Stara", null, null, null);
        when(repository.findByIdAndDeletedAtIsNull(1L)).thenReturn(Optional.of(supplier));

        service().update(1L, new SupplierCommand("Nowa", null, "123", "uwaga"));

        assertThat(supplier.getName()).isEqualTo("Nowa");
        assertThat(supplier.getPhone()).isEqualTo("123");
        assertThat(supplier.getNote()).isEqualTo("uwaga");
    }

    @Test
    void supplierWithOrdersCannotBeDeletedPermanently() {
        Supplier supplier = new Supplier("Dostawca", null, null, null);
        supplier.softDelete(Clock.systemUTC());
        when(repository.findById(1L)).thenReturn(Optional.of(supplier));
        when(purchaseOrders.existsBySupplierId(any())).thenReturn(true);

        assertThatThrownBy(() -> service().deletePermanently(1L))
                .isInstanceOf(InvalidOperationException.class)
                .hasMessage("Dostawca Dostawca ma zamówienia i nie może zostać trwale usunięty");
        verify(repository, never()).delete(supplier);
    }

    @Test
    void supplierWithoutOrdersCanBeDeletedPermanently() {
        Supplier supplier = new Supplier("Dostawca", null, null, null);
        supplier.softDelete(Clock.systemUTC());
        when(repository.findById(1L)).thenReturn(Optional.of(supplier));
        when(purchaseOrders.existsBySupplierId(any())).thenReturn(false);

        service().deletePermanently(1L);

        verify(repository).delete(supplier);
    }
}
