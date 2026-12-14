package pl.warstwa.shop.print;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Dane druku na zamówienie wymieniane z serwerem Warstwa. */
public final class PrintModels {

    /** Sposoby dostawy w kolejności pokazywanej klientowi. */
    public static final List<String> SHIPPING_METHODS = List.of("PARCEL_LOCKER", "COURIER", "PICKUP");

    private PrintModels() {
    }

    /** Co klient może wybrać w formularzu wyceny. */
    public record PrintOptions(List<String> materials, List<String> qualities, int minInfill, int maxInfill,
                               int maxQuantity, int minScale, int maxScale, Map<String, BigDecimal> shippingPrices,
                               BigDecimal freeShippingFrom,
                               int buildX, int buildY, int buildZ) {
    }

    /** Wycena widziana przez klienta (bez kosztów i marży pracowni). */
    public record Quote(BigDecimal gramsPerPiece, BigDecimal hoursPerPiece, boolean minimumApplied, BigDecimal price,
                        BigDecimal unitPrice, Integer readyInDays) {
    }

    public record QuoteView(Long id, String token, String fileName, BigDecimal volumeCm3, double sizeX, double sizeY,
                            double sizeZ, String material, String quality, int infill, int quantity, String color,
                            int scale, int parts, Quote quote, Map<String, BigDecimal> shipping,
                            Map<String, BigDecimal> alternatives, Integer plate, List<Plate> plates) {

        /** Projekt Bambu Studio z co najmniej dwiema płytami: klient wybiera, co wydrukować. */
        public boolean hasPlateChoice() {
            return plates != null && plates.size() > 1;
        }

        public int plateCount() {
            return plates == null ? 0 : plates.size();
        }

        /** Format pliku do oznaczenia na stronie, np. „3MF”. */
        public String fileFormat() {
            int dot = fileName == null ? -1 : fileName.lastIndexOf('.');
            return dot < 0 ? "STL" : fileName.substring(dot + 1).toUpperCase(Locale.ROOT);
        }

        /** Najtańszy materiał z porównania (do wyróżnienia na stronie). */
        public String cheapestMaterial() {
            return alternatives == null ? null : alternatives.entrySet().stream()
                    .min(Map.Entry.comparingByValue()).map(Map.Entry::getKey).orElse(null);
        }

        public BigDecimal shippingFor(String method) {
            return shipping == null ? null : shipping.get(method);
        }

        public BigDecimal totalWith(String method) {
            BigDecimal delivery = shippingFor(method);
            return delivery == null ? quote.price() : quote.price().add(delivery);
        }

        /** Czas druku sztuki jako „5 h 53 min”. */
        public String printTime() {
            long minutes = quote.hoursPerPiece().multiply(BigDecimal.valueOf(60)).longValue();
            return minutes < 60 ? minutes + " min" : (minutes / 60) + " h " + (minutes % 60) + " min";
        }
    }

    /** {@code plate}: płyta projektu Bambu Studio albo {@code null} dla wszystkich płyt. */
    public record QuoteOptions(String material, String quality, int infill, int quantity, String color, int scale,
                               Integer plate) {

        public QuoteOptions(String material, String quality, int infill, int quantity, String color, int scale) {
            this(material, quality, infill, quantity, color, scale, null);
        }
    }

    /** Płyta projektu: numer, nazwa z Bambu Studio (może jej nie być) i wymiary po skalowaniu. */
    public record Plate(int number, String name, int parts, BigDecimal volumeCm3, double sizeX, double sizeY,
                        double sizeZ, boolean thumbnail) {
    }

    /** {@code language}: język maili do klienta (PL albo EN). */
    public record CustomerRequest(String name, String email, String phone, String shippingMethod, String lockerCode,
                                  String address, String notes, String discountCode, String language) {
    }

    /** Przyjęte zlecenie; trafia do sesji jako dane strony z podziękowaniem. */
    public record OrderedPrint(String number, String trackingCode, BigDecimal price, BigDecimal shipping,
                               BigDecimal discount, BigDecimal total) implements Serializable {
    }

    public record Tracking(String number, String status, Instant orderedAt, Instant statusChangedAt, String staffNote,
                           String fileName, String material, int quantity, String shippingMethod, BigDecimal total,
                           boolean paid, boolean payable, BigDecimal refundedAmount) {

        /** Kolejne etapy pokazywane klientowi jako oś postępu. */
        public static final List<String> STEPS = List.of("NEW", "ACCEPTED", "PRINTING", "SHIPPED");

        public boolean reached(String step) {
            int current = STEPS.indexOf(status);
            return current >= 0 && STEPS.indexOf(step) <= current;
        }

        public boolean hasRefund() {
            return refundedAmount != null && refundedAmount.signum() > 0;
        }

        public boolean stopped() {
            return "REJECTED".equals(status) || "CANCELLED".equals(status);
        }
    }
}
