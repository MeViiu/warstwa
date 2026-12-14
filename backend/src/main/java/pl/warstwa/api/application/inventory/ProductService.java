package pl.warstwa.api.application.inventory;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pl.warstwa.api.application.common.SoftDeleteCrudService;
import pl.warstwa.api.domain.common.InvalidOperationException;
import pl.warstwa.api.domain.common.NotFoundException;
import pl.warstwa.api.domain.inventory.Product;
import pl.warstwa.api.infrastructure.persistence.ProductRepository;
import pl.warstwa.api.infrastructure.persistence.UsageRepository;

import java.math.BigDecimal;
import java.time.Clock;
import java.util.Locale;

/** Magazyn sprzedażowy: gotowe produkty. */
@Service
public class ProductService extends SoftDeleteCrudService<Product> {

    private final ProductRepository repository;
    private final UsageRepository usage;

    public ProductService(ProductRepository repository, UsageRepository usage, Clock clock) {
        super(repository, clock, "Produkt");
        this.repository = repository;
        this.usage = usage;
    }

    @Override
    protected void ensureNotReferenced(Product product) {
        if (usage.isProductUsedInRecipe(product.getId()) || usage.isProductUsedInOrder(product.getId())) {
            throw new InvalidOperationException("Produkt " + product.getName()
                    + " występuje w recepturze lub zamówieniu i nie może zostać trwale usunięty");
        }
    }

    @Transactional
    public Product create(ProductCommand command) {
        requireUniqueSku(command.sku());
        Product product = new Product(command.sku(), command.name(), command.price(),
                command.quantity(), command.minQuantity(), command.location());
        product.changeEnglishName(command.nameEn());
        product.changeShopListing(command.listing());
        product.changePersonalization(command.personalization());
        return repository.save(product);
    }

    @Transactional
    public Product update(Long id, ProductCommand command) {
        Product product = getActive(id);
        if (!product.getSku().equals(normalize(command.sku()))) {
            requireUniqueSku(command.sku());
            product.changeSku(command.sku());
        }
        product.changePrice(command.price());
        product.updateDetails(command.name(), command.minQuantity(), command.location());
        product.changeEnglishName(command.nameEn());
        product.changeShopListing(command.listing());
        product.changePersonalization(command.personalization());
        return product;
    }

    /** Produkt po SKU, dla zamówień ze sklepu WWW (sklep nie zna wewnętrznych identyfikatorów). */
    @Transactional(readOnly = true)
    public Product getActiveBySku(String sku) {
        return repository.findBySkuAndDeletedAtIsNull(normalize(sku))
                .orElseThrow(() -> new NotFoundException("Produkt", "SKU " + sku));
    }

    @Transactional
    public Product restock(Long id, BigDecimal amount) {
        Product product = getActive(id);
        product.restock(amount);
        return product;
    }

    private void requireUniqueSku(String sku) {
        if (repository.existsBySku(normalize(sku))) {
            throw new InvalidOperationException("Produkt z SKU " + sku + " już istnieje");
        }
    }

    private static String normalize(String sku) {
        return sku == null ? "" : sku.trim().toUpperCase(Locale.ROOT);
    }
}
