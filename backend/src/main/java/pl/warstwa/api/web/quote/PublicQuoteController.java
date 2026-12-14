package pl.warstwa.api.web.quote;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import pl.warstwa.api.application.quote.ModelLinks;
import pl.warstwa.api.application.quote.PricingService;
import pl.warstwa.api.application.quote.PrintRequestService;
import pl.warstwa.api.domain.common.CustomerLanguage;
import pl.warstwa.api.domain.inventory.FilamentMaterial;
import pl.warstwa.api.domain.quote.CustomerDetails;
import pl.warstwa.api.domain.quote.InvalidModelException;
import pl.warstwa.api.domain.quote.ModelGeometry;
import pl.warstwa.api.domain.quote.ModelPlate;
import pl.warstwa.api.domain.quote.PricingValues;
import pl.warstwa.api.domain.quote.PrintQuality;
import pl.warstwa.api.domain.quote.PrintQuote;
import pl.warstwa.api.domain.quote.PrintRequest;
import pl.warstwa.api.domain.quote.PrintRequestStatus;
import pl.warstwa.api.domain.quote.QuoteOptions;
import pl.warstwa.api.domain.quote.ShippingMethod;
import pl.warstwa.api.infrastructure.security.ShopKeyVerifier;
import pl.warstwa.api.web.publiccatalog.ShopKeyRejectedException;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Wycena i zamówienie wydruku z pliku klienta. Wołać może tylko serwer sklepu (klucz {@code X-Shop-Key});
 * szkic wyceny zmienia się wyłącznie z jego kluczem {@code X-Quote-Token}, którego przeglądarka nie zna.
 */
@RestController
@RequestMapping("/api/v1/public")
public class PublicQuoteController {

    static final String KEY_HEADER = "X-Shop-Key";
    static final String TOKEN_HEADER = "X-Quote-Token";

    private final ShopKeyVerifier keyVerifier;
    private final PrintRequestService service;
    private final PricingService pricing;
    private final ModelLinks links;

    public PublicQuoteController(ShopKeyVerifier keyVerifier, PrintRequestService service, PricingService pricing,
                                 ModelLinks links) {
        this.keyVerifier = keyVerifier;
        this.service = service;
        this.pricing = pricing;
        this.links = links;
    }

    /** Co klient może wybrać: materiały, jakości, granice i ceny dostawy. Bez kosztów pracowni. */
    @GetMapping("/print-options")
    public PrintOptionsResponse options() {
        PricingValues values = pricing.current();
        return new PrintOptionsResponse(List.copyOf(values.pricePerKg().keySet()), List.of(PrintQuality.values()),
                QuoteOptions.MIN_INFILL, QuoteOptions.MAX_INFILL, QuoteOptions.MAX_QUANTITY,
                QuoteOptions.MIN_SCALE, QuoteOptions.MAX_SCALE,
                values.shippingPrices(), values.freeShippingFrom(), values.buildX(), values.buildY(), values.buildZ());
    }

    @PostMapping(path = "/quotes", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public QuoteResponse quote(@RequestHeader(value = KEY_HEADER, required = false) String key,
                               @RequestPart("file") MultipartFile file,
                               @RequestParam FilamentMaterial material,
                               @RequestParam(defaultValue = "STANDARD") PrintQuality quality,
                               @RequestParam(defaultValue = "20") int infill,
                               @RequestParam(defaultValue = "1") int quantity,
                               @RequestParam(required = false) String color,
                               @RequestParam(defaultValue = "100") int scale,
                               @RequestParam(required = false) Integer plate) {
        requireShop(key);
        try {
            PrintRequest draft = service.createDraft(file.getOriginalFilename(), file.getBytes(),
                    new QuoteOptions(material, quality, infill, quantity, color, scale), plate);
            return response(draft, true);
        } catch (IOException e) {
            throw new InvalidModelException("Nie udało się odebrać pliku modelu");
        }
    }

    @PutMapping("/quotes/{id}")
    public QuoteResponse requote(@RequestHeader(value = KEY_HEADER, required = false) String key,
                                 @RequestHeader(value = TOKEN_HEADER, required = false) String token,
                                 @PathVariable Long id, @Valid @RequestBody OptionsRequest request) {
        requireShop(key);
        return response(service.requote(id, token, request.toOptions(), request.plate()), false);
    }

    /**
     * Plik modelu z linku podpisanego przez serwer (Bambu Studio w pracowni). Bez klucza sklepu:
     * link sam w sobie jest uprawnieniem, ważnym 15 minut. Nazwa na końcu adresu jest tylko dla krajalnicy.
     */
    @GetMapping("/model-links/{token}/{fileName}")
    public ResponseEntity<byte[]> modelFromLink(@PathVariable String token, @PathVariable String fileName) {
        long id = links.verify(token);
        PrintRequest request = service.get(id);
        byte[] model = service.model(id);
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment()
                        .filename(PrintRequestController.downloadName(request, model), StandardCharsets.UTF_8)
                        .build().toString())
                .header(HttpHeaders.CACHE_CONTROL, "no-store")
                .header("X-Content-Type-Options", "nosniff")
                .body(model);
    }

    /** Podgląd płyty projektu (PNG przygotowany przez serwer), tylko z kluczem szkicu. */
    @GetMapping("/quotes/{id}/plates/{plate}/thumbnail")
    public ResponseEntity<byte[]> plateThumbnail(@RequestHeader(value = KEY_HEADER, required = false) String key,
                                                 @RequestHeader(value = TOKEN_HEADER, required = false) String token,
                                                 @PathVariable Long id, @PathVariable int plate) {
        requireShop(key);
        return png(service.draftPlateThumbnail(id, token, plate));
    }

    /** Obrazek PNG bez zgadywania typu przez przeglądarkę; pamiętany tylko przez przeglądarkę klienta. */
    static ResponseEntity<byte[]> png(byte[] image) {
        return ResponseEntity.ok()
                .contentType(MediaType.IMAGE_PNG)
                .header("X-Content-Type-Options", "nosniff")
                .header(HttpHeaders.CACHE_CONTROL, "private, max-age=3600")
                .body(image);
    }

    @GetMapping("/quotes/{id}")
    public QuoteResponse draft(@RequestHeader(value = KEY_HEADER, required = false) String key,
                               @RequestHeader(value = TOKEN_HEADER, required = false) String token,
                               @PathVariable Long id) {
        requireShop(key);
        return response(service.draft(id, token), false);
    }

    @PostMapping("/quotes/{id}/order")
    @ResponseStatus(HttpStatus.CREATED)
    public OrderedPrint order(@RequestHeader(value = KEY_HEADER, required = false) String key,
                              @RequestHeader(value = TOKEN_HEADER, required = false) String token,
                              @PathVariable Long id, @Valid @RequestBody CustomerRequest request) {
        requireShop(key);
        PrintRequest ordered = service.order(id, token, request.toDetails(), request.discountCode());
        return new OrderedPrint(ordered.getNumber(), ordered.getTrackingCode(), ordered.getQuote().price(),
                ordered.getShippingPrice(), ordered.getDiscountAmount(), ordered.total());
    }

    @GetMapping("/print-requests/{number}")
    public TrackingResponse track(@RequestHeader(value = KEY_HEADER, required = false) String key,
                                  @PathVariable String number, @RequestParam String code) {
        requireShop(key);
        return TrackingResponse.from(service.track(number, code));
    }

    private QuoteResponse response(PrintRequest request, boolean withToken) {
        return QuoteResponse.from(request, pricing.current(), withToken, service.alternatives(request));
    }

    private void requireShop(String key) {
        if (!keyVerifier.isValid(key)) {
            throw new ShopKeyRejectedException();
        }
    }

    public record PrintOptionsResponse(List<FilamentMaterial> materials, List<PrintQuality> qualities,
                                       int minInfill, int maxInfill, int maxQuantity, int minScale, int maxScale,
                                       Map<ShippingMethod, BigDecimal> shippingPrices, BigDecimal freeShippingFrom,
                                       int buildX, int buildY, int buildZ) {
    }

    /** @param plate płyta projektu Bambu Studio; {@code null} to wszystkie płyty */
    public record OptionsRequest(@NotNull FilamentMaterial material, PrintQuality quality, int infill, int quantity,
                                 @Size(max = 40) String color, Integer scale, Integer plate) {

        QuoteOptions toOptions() {
            return new QuoteOptions(material, quality, infill, quantity, color, scale == null ? 100 : scale);
        }
    }

    public record CustomerRequest(@Size(max = 120) String name, @Size(max = 160) String email, @Size(max = 20) String phone,
                                  @NotNull ShippingMethod shippingMethod, @Size(max = 10) String lockerCode,
                                  @Size(max = 200) String address, @Size(max = 1000) String notes,
                                  @Size(max = 30) String discountCode, CustomerLanguage language) {

        CustomerDetails toDetails() {
            return new CustomerDetails(name, email, phone, shippingMethod, lockerCode, address, notes, language);
        }
    }

    /**
     * Wycena dla klienta. {@code token} jest tylko w odpowiedzi na utworzenie szkicu (sklep zapisuje go w sesji).
     *
     * @param shipping cena każdej formy dostawy przy tej wartości zamówienia (uwzględnia darmową dostawę)
     */
    public record QuoteResponse(Long id, String token, String fileName, BigDecimal volumeCm3, double sizeX, double sizeY,
                                double sizeZ, FilamentMaterial material, PrintQuality quality, int infill, int quantity,
                                String color, int scale, int parts, PublicQuote quote,
                                Map<ShippingMethod, BigDecimal> shipping, Map<FilamentMaterial, BigDecimal> alternatives,
                                Integer plate, List<PlateResponse> plates) {

        static QuoteResponse from(PrintRequest request, PricingValues pricing, boolean withToken,
                                  Map<FilamentMaterial, BigDecimal> alternatives) {
            QuoteOptions options = request.options();
            Map<ShippingMethod, BigDecimal> shipping = new EnumMap<>(ShippingMethod.class);
            for (ShippingMethod method : ShippingMethod.values()) {
                shipping.put(method, pricing.shippingPrice(method, request.getQuote().price()));
            }
            ModelGeometry geometry = request.getGeometry().scaled(options.scalePercent() / 100.0);
            return new QuoteResponse(request.getId(), withToken ? request.getDraftToken() : null, request.getFileName(),
                    geometry.volumeCm3(), round(geometry.sizeX()), round(geometry.sizeY()), round(geometry.sizeZ()),
                    options.material(), options.quality(), options.infillPercent(), options.quantity(), options.color(),
                    options.scalePercent(), geometry.parts(), PublicQuote.from(request.getQuote()), shipping, alternatives,
                    request.getPlate(), request.getPlates().stream()
                            .map(p -> PlateResponse.from(p, options.scalePercent())).toList());
        }

        private static double round(double millimetres) {
            return Math.round(millimetres * 10) / 10.0;
        }
    }

    /** Płyta projektu do wyboru: numer, nazwa z Bambu Studio i wymiary po skalowaniu. */
    /** {@code thumbnail}: czy jest podgląd płyty pod {@code /quotes/{id}/plates/{number}/thumbnail}. */
    public record PlateResponse(int number, String name, int parts, BigDecimal volumeCm3, double sizeX, double sizeY,
                                double sizeZ, boolean thumbnail) {

        static PlateResponse from(ModelPlate plate, int scalePercent) {
            ModelGeometry g = plate.geometry().scaled(scalePercent / 100.0);
            return new PlateResponse(plate.plateNumber(), plate.plateName(), g.parts(), g.volumeCm3(),
                    QuoteResponse.round(g.sizeX()), QuoteResponse.round(g.sizeY()), QuoteResponse.round(g.sizeZ()),
                    plate.hasThumbnail());
        }
    }

    /**
     * Wycena widziana przez klienta: zużycie, czas i cena. Rozbicie kosztów i marża zostają w pracowni.
     */
    public record PublicQuote(BigDecimal gramsPerPiece, BigDecimal hoursPerPiece, boolean minimumApplied,
                              BigDecimal price, BigDecimal unitPrice, Integer readyInDays) {

        static PublicQuote from(PrintQuote quote) {
            return new PublicQuote(quote.gramsPerPiece(), quote.hoursPerPiece(), quote.minimumApplied(), quote.price(),
                    quote.unitPrice(), quote.readyInDays());
        }
    }

    public record OrderedPrint(String number, String trackingCode, BigDecimal price, BigDecimal shipping,
                               BigDecimal discount, BigDecimal total) {
    }

    /** Tylko to, co klient sam podał albo powinien wiedzieć: bez danych innych osób ani kosztów pracowni. */
    public record TrackingResponse(String number, PrintRequestStatus status, Instant orderedAt, Instant statusChangedAt,
                                   String staffNote, String fileName, FilamentMaterial material, int quantity,
                                   ShippingMethod shippingMethod, BigDecimal total, boolean paid, boolean payable,
                                   BigDecimal refundedAmount) {

        static TrackingResponse from(PrintRequest request) {
            return new TrackingResponse(request.getNumber(), request.getStatus(), request.getOrderedAt(),
                    request.getStatusChangedAt(), request.getStaffNote(), request.getFileName(),
                    request.options().material(), request.options().quantity(), request.getShippingMethod(),
                    request.total(), request.isPaid(), request.canBePaid(), request.getRefundedAmount());
        }
    }
}
