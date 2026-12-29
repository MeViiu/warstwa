package pl.warstwa.desktop.api.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

/**
 * Dane wymieniane z serwerem Warstwa. Pola, których aplikacja nie używa, są pomijane przy odczycie,
 * więc nowsze wersje serwera nie psują starszej aplikacji.
 */
public final class StaffDtos {

    private StaffDtos() {
    }

    public record LoginRequest(String username, String password) {
    }

    public record LoginResult(String token, Instant expiresAt, String username, String fullName, String role) {
    }

    /** Pulpit; pola, których rola nie widzi, przychodzą puste. */
    public record Dashboard(BigDecimal salesToday, Long ordersToHandle, Integer printersRunning, Integer printersTotal,
                            Long lowMaterials, List<Alert> alerts) {

        public List<Alert> safeAlerts() {
            return alerts == null ? List.of() : alerts;
        }
    }

    /** {@code severity}: CRITICAL, WARNING albo INFO. */
    public record Alert(String severity, String type, String message) {
    }

    /** Zlecenie druku z pliku klienta z pełnym rozbiciem kosztów. */
    public record PrintRequest(long id, String number, String status, Instant orderedAt, String customerName,
                               String customerEmail, String customerPhone, String shippingMethod, String lockerCode,
                               String address, String notes, String fileName, BigDecimal volumeCm3, double sizeX,
                               double sizeY, double sizeZ, int triangles, String material, String quality, int infill,
                               int quantity, String color, int scale, int parts, PrintCosts quote,
                               BigDecimal shippingPrice, BigDecimal total, String staffNote, String statusChangedBy,
                               Instant statusChangedAt, Instant paidAt, String discountCode, BigDecimal discountAmount,
                               BigDecimal refundedAmount, BigDecimal refundable, String language, Integer plate,
                               String plateName, int plateCount, List<PlateInfo> plates) {

        public List<PlateInfo> safePlates() {
            return plates == null ? List.of() : plates;
        }

        /** Płyty do pokazania: wybrana przez klienta albo wszystkie, gdy zamówił cały projekt. */
        public List<PlateInfo> platesToPrint() {
            return safePlates().stream().filter(p -> plate == null || p.number() == plate).toList();
        }

        public boolean paid() {
            return paidAt != null;
        }

        public boolean inEnglish() {
            return "EN".equals(language);
        }

        /** Klient zamówił jedną płytę z kilku w projekcie Bambu Studio. */
        public boolean singlePlate() {
            return plate != null;
        }
    }

    /** Płyta projektu Bambu Studio; {@code thumbnail}: czy serwer ma jej podgląd. */
    public record PlateInfo(int number, String name, int parts, boolean thumbnail) {
    }

    public record PrintCosts(BigDecimal gramsPerPiece, BigDecimal hoursPerPiece, BigDecimal materialCost,
                             BigDecimal energyCost, BigDecimal machineCost, BigDecimal labourCost, BigDecimal margin,
                             boolean minimumApplied, BigDecimal price, BigDecimal unitPrice, Integer readyInDays) {
    }

    public record PrintStatusRequest(String status, String note) {
    }

    /** Link do pliku modelu ważny kilkanaście minut, bez logowania (dla Bambu Studio). */
    public record ModelLink(String path, String fileName, Instant expiresAt) {
    }

    public record Order(long id, String number, String customerName, String customerEmail, String status,
                        List<OrderItem> items, BigDecimal total, String discountCode, BigDecimal discountAmount,
                        BigDecimal refundedAmount, BigDecimal refundable, String language, Instant createdAt,
                        List<StatusChange> history) {

        public List<OrderItem> safeItems() {
            return items == null ? List.of() : items;
        }

        public List<StatusChange> safeHistory() {
            return history == null ? List.of() : history;
        }

        public boolean inEnglish() {
            return "EN".equals(language);
        }
    }

    /** {@code personalization}: napis klienta na tej pozycji albo null. */
    public record OrderItem(Long productId, String productName, int quantity, BigDecimal unitPrice,
                            String personalization) {

        public boolean hasPersonalization() {
            return personalization != null && !personalization.isBlank();
        }

        public BigDecimal lineTotal() {
            return unitPrice.multiply(BigDecimal.valueOf(quantity));
        }
    }

    public record StatusChange(String fromStatus, String toStatus, String changedBy, Instant changedAt) {
    }

    public record StatusRequest(String status) {
    }

    /** Produkt sklepu z polami do edycji; {@code imageIds}: zdjęcia, pierwsze jest główne. */
    public record Product(long id, String sku, String name, String nameEn, BigDecimal price, BigDecimal quantity,
                          BigDecimal minQuantity, boolean low, String availability, String location, String category,
                          String description, String descriptionEn, String material, String color, boolean featured,
                          Integer leadTimeDays, String personalizationLabel, String personalizationLabelEn,
                          Integer personalizationMaxLength, boolean personalizationRequired,
                          BigDecimal personalizationSurcharge, List<Long> imageIds, Instant deletedAt) {

        public boolean personalized() {
            return personalizationMaxLength != null && personalizationMaxLength > 0;
        }

        public List<Long> safeImageIds() {
            return imageIds == null ? List.of() : imageIds;
        }
    }

    /** Materiał produkcyjny; {@code purchasePricePerUnit} widzi tylko kierownictwo (dla innych null). */
    public record Material(long id, String kind, String name, BigDecimal quantity, BigDecimal minQuantity, String unit,
                           boolean low, String location, String material, String colorHex, String qrCode,
                           String category, BigDecimal purchasePricePerUnit, Instant deletedAt) {

        public boolean filament() {
            return "FILAMENT".equals(kind);
        }
    }

    /** Zwrot pieniędzy; {@code method}: ONLINE (przez operatora płatności) albo MANUAL (gotówka, przelew). */
    public record Refund(long id, String reference, BigDecimal amount, String reason, String method, boolean cancelled,
                         String createdBy, Instant createdAt) {

        public boolean online() {
            return "ONLINE".equals(method);
        }
    }

    public record RefundRequest(BigDecimal amount, String reason, boolean cancel) {
    }
}
