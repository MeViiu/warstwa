package pl.warstwa.desktop.api.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/** Magazyn (zapis), pracownicy, rabaty, cennik, raporty, maile, dostawy, produkcja i drukarki. */
public final class ManagementDtos {

    private ManagementDtos() {
    }

    public record ProductRequest(String sku, String name, String nameEn, BigDecimal price, BigDecimal quantity,
                                 BigDecimal minQuantity, String location, String category, String description,
                                 String descriptionEn, String material, String color, boolean featured,
                                 Integer leadTimeDays, String personalizationLabel, String personalizationLabelEn,
                                 int personalizationMaxLength, boolean personalizationRequired,
                                 BigDecimal personalizationSurcharge) {
    }

    /** Pole {@code kind} (FILAMENT albo ACCESSORY) mówi serwerowi, które pola są ważne. */
    public record MaterialRequest(String kind, String name, String material, String colorHex, String category,
                                  BigDecimal quantity, BigDecimal minQuantity, String location,
                                  BigDecimal purchasePricePerUnit) {
    }

    public record AmountRequest(BigDecimal amount) {
    }

    public record Employee(long id, String username, String fullName, String role, boolean active) {
    }

    /** {@code password}: przy zmianie danych puste znaczy „bez zmiany hasła”. */
    public record EmployeeRequest(String username, String fullName, String role, boolean active, String password) {
    }

    public record Email(long id, String recipient, String subject, String body, String status, int attempts,
                        String lastError, Instant createdAt, Instant sentAt) {
    }

    /** {@code type}: PERCENT albo AMOUNT; {@code scope}: ALL, SHOP albo PRINT. */
    public record Discount(long id, String code, String description, String type, BigDecimal value, String scope,
                           BigDecimal minOrderValue, Integer maxUses, int usedCount, LocalDate validFrom,
                           LocalDate validUntil, boolean active, Instant deletedAt) {
    }

    public record DiscountRequest(String code, String description, String type, BigDecimal value, String scope,
                                  BigDecimal minOrderValue, Integer maxUses, LocalDate validFrom, LocalDate validUntil,
                                  boolean active) {
    }

    /** Cennik druku z pliku; mapy mają klucze materiałów (PLA…) i sposobów dostawy (PARCEL_LOCKER…). */
    public record Pricing(Map<String, BigDecimal> pricePerKg, BigDecimal energyPricePerKwh, int printerPowerWatts,
                          BigDecimal machineRatePerHour, BigDecimal labourRatePerHour, int labourMinutesPerOrder,
                          BigDecimal marginPercent, BigDecimal minimumPrice, BigDecimal gramsPerHour,
                          BigDecimal wastePercent, int buildX, int buildY, int buildZ,
                          Map<String, BigDecimal> shippingPrices, BigDecimal freeShippingFrom, int printerCount) {
    }

    public record SalesReport(LocalDate from, LocalDate to, Totals totals, List<Day> days,
                              List<ProductLine> topProducts, List<CodeLine> discountCodes, List<MethodLine> methods) {

        public List<Day> safeDays() {
            return days == null ? List.of() : days;
        }
    }

    public record Totals(BigDecimal gross, BigDecimal shop, BigDecimal print, BigDecimal refunds, BigDecimal net,
                         int shopCount, int printCount, int refundCount, BigDecimal average, BigDecimal discounts) {
    }

    public record Day(LocalDate date, BigDecimal shop, BigDecimal print, BigDecimal refunds) {

        public BigDecimal income() {
            return nz(shop).add(nz(print));
        }
    }

    public record ProductLine(String name, int quantity, BigDecimal value) {
    }

    public record CodeLine(String code, int uses, BigDecimal discount, BigDecimal revenue) {
    }

    public record MethodLine(boolean online, int payments, BigDecimal paid, int refunds, BigDecimal refunded) {
    }

    public record Supplier(long id, String name, String email, String phone, String note) {
    }

    public record SupplierRequest(String name, String email, String phone, String note) {
    }

    /** Zamówienie u dostawcy; ceny ({@code total}, {@code unitPrice}) widzi tylko kierownictwo. */
    public record PurchaseOrder(long id, String number, Long supplierId, String supplierName, String supplierEmail,
                                String status, List<PurchaseLine> lines, BigDecimal total, Instant createdAt,
                                Instant orderedAt, Instant receivedAt, String receivedBy) {

        public List<PurchaseLine> safeLines() {
            return lines == null ? List.of() : lines;
        }
    }

    public record PurchaseLine(Long materialId, String materialName, BigDecimal quantity, String unit,
                               BigDecimal unitPrice, BigDecimal inStock) {
    }

    public record Suggestion(Long materialId, String materialName, BigDecimal inStock, BigDecimal minQuantity,
                             BigDecimal suggestedQuantity, String unit) {
    }

    public record FromSuggestionsRequest(long supplierId) {
    }

    public record PurchaseStatusRequest(String status) {
    }

    /** Receptura: z czego jest produkt i ile sztuk da się zrobić z obecnego stanu. */
    public record Recipe(long id, Long productId, String productName, List<RecipeItem> items, int maxUnits,
                         String bottleneck) {

        public List<RecipeItem> safeItems() {
            return items == null ? List.of() : items;
        }
    }

    public record RecipeItem(Long materialId, String materialName, BigDecimal amountPerUnit, String unit,
                             BigDecimal inStock, int enoughForUnits) {
    }

    public record ProduceRequest(int units) {
    }

    public record ProductionRun(long id, Long recipeId, int units, String performedBy, Instant createdAt) {
    }

    /** Stan drukarki Bambu z AMS; {@code state}: IDLE, PREPARING, RUNNING, PAUSED, FINISHED, FAILED, OFFLINE. */
    public record PrinterStatus(Printer printer, String state, String jobName, int progressPercent, int layer,
                                int totalLayers, int remainingMinutes, double nozzleTemperature,
                                double bedTemperature, List<AmsSlot> ams, Instant fetchedAt) {

        public List<AmsSlot> safeAms() {
            return ams == null ? List.of() : ams;
        }
    }

    public record Printer(long id, String name, String model) {
    }

    public record AmsSlot(int amsIndex, int trayIndex, String material, String colorHex, int remainPercent,
                          boolean active, boolean low, String stockFilamentName, BigDecimal stockFilamentGrams) {
    }

    private static BigDecimal nz(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }
}
