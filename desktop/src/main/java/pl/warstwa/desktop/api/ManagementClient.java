package pl.warstwa.desktop.api;

import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import pl.warstwa.desktop.api.dto.ManagementDtos.AmountRequest;
import pl.warstwa.desktop.api.dto.ManagementDtos.Discount;
import pl.warstwa.desktop.api.dto.ManagementDtos.DiscountRequest;
import pl.warstwa.desktop.api.dto.ManagementDtos.Email;
import pl.warstwa.desktop.api.dto.ManagementDtos.Employee;
import pl.warstwa.desktop.api.dto.ManagementDtos.EmployeeRequest;
import pl.warstwa.desktop.api.dto.ManagementDtos.FromSuggestionsRequest;
import pl.warstwa.desktop.api.dto.ManagementDtos.MaterialRequest;
import pl.warstwa.desktop.api.dto.ManagementDtos.Pricing;
import pl.warstwa.desktop.api.dto.ManagementDtos.PrinterStatus;
import pl.warstwa.desktop.api.dto.ManagementDtos.ProduceRequest;
import pl.warstwa.desktop.api.dto.ManagementDtos.ProductRequest;
import pl.warstwa.desktop.api.dto.ManagementDtos.ProductionRun;
import pl.warstwa.desktop.api.dto.ManagementDtos.PurchaseOrder;
import pl.warstwa.desktop.api.dto.ManagementDtos.PurchaseStatusRequest;
import pl.warstwa.desktop.api.dto.ManagementDtos.Recipe;
import pl.warstwa.desktop.api.dto.ManagementDtos.SalesReport;
import pl.warstwa.desktop.api.dto.ManagementDtos.Suggestion;
import pl.warstwa.desktop.api.dto.ManagementDtos.Supplier;
import pl.warstwa.desktop.api.dto.ManagementDtos.SupplierRequest;
import pl.warstwa.desktop.api.dto.StaffDtos.Material;
import pl.warstwa.desktop.api.dto.StaffDtos.Product;

import java.time.LocalDate;
import java.util.List;

/**
 * Wszystko poza obsługą zamówień: magazyn (zmiany, zdjęcia, kosz), pracownicy, rabaty, cennik, raporty,
 * maile, dostawy, produkcja i drukarki. Te same adresy co w aplikacji na telefonie.
 */
@Component
public class ManagementClient {

    private static final String PRODUCTS = "/api/v1/products";
    private static final String MATERIALS = "/api/v1/materials";

    private final ApiTransport api;

    public ManagementClient(ApiTransport api) {
        this.api = api;
    }

    // --- Magazyn ---

    public Product product(long id) {
        return api.get(PRODUCTS + "/{id}", Product.class, id);
    }

    public Product saveProduct(Long id, ProductRequest request) {
        return id == null ? api.send(HttpMethod.POST, PRODUCTS, request, Product.class)
                : api.send(HttpMethod.PUT, PRODUCTS + "/{id}", request, Product.class, id);
    }

    public Product restockProduct(long id, AmountRequest request) {
        return api.send(HttpMethod.POST, PRODUCTS + "/{id}/restock", request, Product.class, id);
    }

    public Material saveMaterial(Long id, MaterialRequest request) {
        return id == null ? api.send(HttpMethod.POST, MATERIALS, request, Material.class)
                : api.send(HttpMethod.PUT, MATERIALS + "/{id}", request, Material.class, id);
    }

    public Material restockMaterial(long id, AmountRequest request) {
        return api.send(HttpMethod.POST, MATERIALS + "/{id}/restock", request, Material.class, id);
    }

    /** Zdjęcia produktu po zmianie; pierwsze jest główne. */
    public List<Long> addProductImage(long id, String fileName, byte[] content) {
        return api.upload(PRODUCTS + "/{id}/images", fileName, content, new ParameterizedTypeReference<>() {
        }, id);
    }

    public List<Long> removeProductImage(long id, long imageId) {
        return api.sendForList(HttpMethod.DELETE, PRODUCTS + "/{id}/images/{imageId}",
                new ParameterizedTypeReference<>() {
                }, id, imageId);
    }

    public List<Long> makeMainProductImage(long id, long imageId) {
        return api.sendForList(HttpMethod.POST, PRODUCTS + "/{id}/images/{imageId}/main",
                new ParameterizedTypeReference<>() {
                }, id, imageId);
    }

    /** Miniatura zdjęcia (adres publiczny serwera, ten sam co w sklepie). */
    public byte[] thumbnail(long imageId) {
        return api.bytes("/api/v1/public/images/{id}?size=thumb", MediaType.IMAGE_JPEG, imageId);
    }

    // --- Kosz: produkty i materiały ---

    public List<Product> productsTrash() {
        return api.list(PRODUCTS + "/trash", new ParameterizedTypeReference<>() {
        });
    }

    public List<Material> materialsTrash() {
        return api.list(MATERIALS + "/trash", new ParameterizedTypeReference<>() {
        });
    }

    public List<Discount> discountsTrash() {
        return api.list("/api/v1/discount-codes/trash", new ParameterizedTypeReference<>() {
        });
    }

    /** {@code area}: „products”, „materials” albo „discount-codes”. */
    public void trash(String area, long id) {
        api.delete("/api/v1/" + checked(area) + "/{id}", id);
    }

    public void restore(String area, long id) {
        api.send(HttpMethod.POST, "/api/v1/" + checked(area) + "/{id}/restore", null, Void.class, id);
    }

    public void deleteForever(String area, long id) {
        api.delete("/api/v1/" + checked(area) + "/{id}/permanent", id);
    }

    private static String checked(String area) {
        if (area == null || !List.of("products", "materials", "discount-codes").contains(area)) {
            throw new IllegalArgumentException("Nieznana część kosza: " + area);
        }
        return area;
    }

    // --- Pracownicy i maile ---

    public List<Employee> employees() {
        return api.list("/api/v1/employees", new ParameterizedTypeReference<>() {
        });
    }

    public Employee saveEmployee(Long id, EmployeeRequest request) {
        return id == null ? api.send(HttpMethod.POST, "/api/v1/employees", request, Employee.class)
                : api.send(HttpMethod.PUT, "/api/v1/employees/{id}", request, Employee.class, id);
    }

    public List<Email> emails() {
        return api.list("/api/v1/emails", new ParameterizedTypeReference<>() {
        });
    }

    // --- Rabaty i cennik ---

    public List<Discount> discounts() {
        return api.list("/api/v1/discount-codes", new ParameterizedTypeReference<>() {
        });
    }

    public Discount saveDiscount(Long id, DiscountRequest request) {
        return id == null ? api.send(HttpMethod.POST, "/api/v1/discount-codes", request, Discount.class)
                : api.send(HttpMethod.PUT, "/api/v1/discount-codes/{id}", request, Discount.class, id);
    }

    public Pricing pricing() {
        return api.get("/api/v1/pricing", Pricing.class);
    }

    public Pricing savePricing(Pricing pricing) {
        return api.send(HttpMethod.PUT, "/api/v1/pricing", pricing, Pricing.class);
    }

    // --- Raporty ---

    public SalesReport salesReport(LocalDate from, LocalDate to) {
        return api.get("/api/v1/reports/sales?from={from}&to={to}", SalesReport.class, from, to);
    }

    public byte[] salesReportCsv(LocalDate from, LocalDate to) {
        return api.bytes("/api/v1/reports/sales/csv?from={from}&to={to}", MediaType.parseMediaType("text/csv"),
                from, to);
    }

    // --- Dostawy ---

    public List<Suggestion> purchaseSuggestions() {
        return api.list("/api/v1/purchase-orders/suggestions", new ParameterizedTypeReference<>() {
        });
    }

    public List<PurchaseOrder> purchaseOrders() {
        return api.list("/api/v1/purchase-orders", new ParameterizedTypeReference<>() {
        });
    }

    public PurchaseOrder orderShortages(long supplierId) {
        return api.send(HttpMethod.POST, "/api/v1/purchase-orders/from-suggestions",
                new FromSuggestionsRequest(supplierId), PurchaseOrder.class);
    }

    public PurchaseOrder changePurchaseStatus(long id, String status) {
        return api.send(HttpMethod.PATCH, "/api/v1/purchase-orders/{id}/status", new PurchaseStatusRequest(status),
                PurchaseOrder.class, id);
    }

    public List<Supplier> suppliers() {
        return api.list("/api/v1/suppliers", new ParameterizedTypeReference<>() {
        });
    }

    public Supplier createSupplier(SupplierRequest request) {
        return api.send(HttpMethod.POST, "/api/v1/suppliers", request, Supplier.class);
    }

    // --- Produkcja i drukarki ---

    public List<Recipe> recipes() {
        return api.list("/api/v1/recipes", new ParameterizedTypeReference<>() {
        });
    }

    public ProductionRun produce(long recipeId, int units) {
        return api.send(HttpMethod.POST, "/api/v1/recipes/{id}/produce", new ProduceRequest(units),
                ProductionRun.class, recipeId);
    }

    public List<PrinterStatus> printers() {
        return api.list("/api/v1/printers/status", new ParameterizedTypeReference<>() {
        });
    }
}
