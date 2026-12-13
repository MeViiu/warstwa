package pl.warstwa.api.application.inventory;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import pl.warstwa.api.domain.common.InvalidOperationException;
import pl.warstwa.api.domain.common.NotFoundException;
import pl.warstwa.api.domain.inventory.Product;
import pl.warstwa.api.domain.inventory.ProductCategory;
import pl.warstwa.api.domain.inventory.ShopListing;
import pl.warstwa.api.infrastructure.persistence.ProductRepository;
import pl.warstwa.api.infrastructure.persistence.UsageRepository;

import java.math.BigDecimal;
import java.time.Clock;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProductServiceTest {

    @Mock
    private ProductRepository repository;
    @Mock
    private UsageRepository usage;

    private ProductService service() {
        return new ProductService(repository, usage, Clock.systemUTC());
    }

    private static ProductCommand command(String sku, String price) {
        return new ProductCommand(sku, "Brelok", " Keyring ", new BigDecimal(price), new BigDecimal("5"),
                new BigDecimal("2"), "A1",
                new ShopListing(ProductCategory.KEYRINGS, "Opis", null, null, "czarny", true, 4));
    }

    private static Product product() {
        return new Product("BRL-LOGO", "Brelok", new BigDecimal("19.90"), new BigDecimal("5"), new BigDecimal("2"), "A1");
    }

    @Test
    void createSavesProductWithEnglishNameAndListing() {
        when(repository.existsBySku("BRL-LOGO")).thenReturn(false);
        when(repository.save(any(Product.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Product created = service().create(command(" brl-logo ", "19.90"));

        assertThat(created.getSku()).isEqualTo("BRL-LOGO");
        assertThat(created.getNameEn()).isEqualTo("Keyring");
        assertThat(created.getQuantity()).isEqualByComparingTo("5");
        assertThat(created.getCategory()).isEqualTo(ProductCategory.KEYRINGS);
        assertThat(created.isFeatured()).isTrue();
    }

    @Test
    void createRejectsDuplicateSku() {
        when(repository.existsBySku("BRL-LOGO")).thenReturn(true);

        assertThatThrownBy(() -> service().create(command("brl-logo", "19.90")))
                .isInstanceOf(InvalidOperationException.class)
                .hasMessage("Produkt z SKU brl-logo już istnieje");
        verify(repository, never()).save(any());
    }

    @Test
    void updateChangesPriceDetailsAndListingButNotStock() {
        Product product = product();
        when(repository.findByIdAndDeletedAtIsNull(1L)).thenReturn(Optional.of(product));

        service().update(1L, new ProductCommand("BRL-LOGO", "Nowa nazwa", null, new BigDecimal("25.00"),
                new BigDecimal("99"), new BigDecimal("3"), "B2", null));

        assertThat(product.getName()).isEqualTo("Nowa nazwa");
        assertThat(product.getPrice()).isEqualByComparingTo("25.00");
        assertThat(product.getMinQuantity()).isEqualByComparingTo("3");
        assertThat(product.getLocation()).isEqualTo("B2");
        assertThat(product.getQuantity()).isEqualByComparingTo("5");
        assertThat(product.getNameEn()).isNull();
        verify(repository, never()).existsBySku(any());
    }

    @Test
    void updateWithSameSkuInOtherCaseDoesNotCheckDuplicates() {
        Product product = product();
        when(repository.findByIdAndDeletedAtIsNull(1L)).thenReturn(Optional.of(product));

        service().update(1L, command(" brl-logo", "19.90"));

        verify(repository, never()).existsBySku(any());
    }

    @Test
    void updateToTakenSkuIsRejected() {
        Product product = product();
        when(repository.findByIdAndDeletedAtIsNull(1L)).thenReturn(Optional.of(product));
        when(repository.existsBySku("INNE")).thenReturn(true);

        assertThatThrownBy(() -> service().update(1L, command("inne", "19.90")))
                .isInstanceOf(InvalidOperationException.class);
        assertThat(product.getSku()).isEqualTo("BRL-LOGO");
    }

    @Test
    void updateToFreeSkuChangesIt() {
        Product product = product();
        when(repository.findByIdAndDeletedAtIsNull(1L)).thenReturn(Optional.of(product));
        when(repository.existsBySku("NOWE")).thenReturn(false);

        service().update(1L, command("nowe", "19.90"));

        assertThat(product.getSku()).isEqualTo("NOWE");
    }

    @Test
    void findsActiveProductBySkuIgnoringCase() {
        Product product = product();
        when(repository.findBySkuAndDeletedAtIsNull("BRL-LOGO")).thenReturn(Optional.of(product));

        assertThat(service().getActiveBySku(" brl-logo ")).isSameAs(product);
    }

    @Test
    void unknownSkuGivesNotFound() {
        when(repository.findBySkuAndDeletedAtIsNull("BRAK")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service().getActiveBySku("brak"))
                .isInstanceOf(NotFoundException.class)
                .hasMessage("Produkt SKU brak nie istnieje");
    }

    @Test
    void nullSkuIsTreatedAsEmpty() {
        when(repository.findBySkuAndDeletedAtIsNull("")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service().getActiveBySku(null)).isInstanceOf(NotFoundException.class);
    }

    @Test
    void restockIncreasesQuantity() {
        Product product = product();
        when(repository.findByIdAndDeletedAtIsNull(1L)).thenReturn(Optional.of(product));

        service().restock(1L, new BigDecimal("4"));

        assertThat(product.getQuantity()).isEqualByComparingTo("9");
    }

    @Test
    void productUsedInRecipeCannotBeDeletedPermanently() {
        Product product = product();
        product.softDelete(Clock.systemUTC());
        when(repository.findById(1L)).thenReturn(Optional.of(product));
        when(usage.isProductUsedInRecipe(any())).thenReturn(true);

        assertThatThrownBy(() -> service().deletePermanently(1L))
                .isInstanceOf(InvalidOperationException.class)
                .hasMessage("Produkt Brelok występuje w recepturze lub zamówieniu i nie może zostać trwale usunięty");
        verify(repository, never()).delete(product);
    }

    @Test
    void unusedTrashedProductCanBeDeletedPermanently() {
        Product product = product();
        product.softDelete(Clock.systemUTC());
        when(repository.findById(1L)).thenReturn(Optional.of(product));

        service().deletePermanently(1L);

        verify(repository).delete(product);
    }
}
