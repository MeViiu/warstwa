package pl.warstwa.api.domain.production;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import pl.warstwa.api.domain.common.InvalidOperationException;
import pl.warstwa.api.domain.common.SoftDeletableEntity;
import pl.warstwa.api.domain.inventory.Product;
import pl.warstwa.api.domain.inventory.ProductionMaterial;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Receptura: z jakich materiałów i w jakiej ilości powstaje jedna sztuka produktu. */
@Entity
@Table(name = "recipes", schema = "produkcja")
public class Recipe extends SoftDeletableEntity {

    @ManyToOne(optional = false, fetch = FetchType.EAGER)
    @JoinColumn(name = "product_id")
    private Product product;

    @OneToMany(mappedBy = "recipe", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    private List<RecipeItem> items = new ArrayList<>();

    protected Recipe() {
    }

    public Recipe(Product product) {
        changeProduct(product);
    }

    public final void changeProduct(Product newProduct) {
        if (newProduct == null) {
            throw new InvalidOperationException("Receptura musi wskazywać produkt");
        }
        product = newProduct;
    }

    public void addItem(ProductionMaterial material, BigDecimal amountPerUnit) {
        boolean alreadyUsed = items.stream().anyMatch(item -> item.getMaterial().equals(material));
        if (alreadyUsed) {
            throw new InvalidOperationException("Materiał " + material.getName() + " jest już w recepturze");
        }
        items.add(new RecipeItem(this, material, amountPerUnit));
    }

    public void clearItems() {
        items.clear();
    }

    public Product getProduct() {
        return product;
    }

    public List<RecipeItem> getItems() {
        return Collections.unmodifiableList(items);
    }
}
