package pl.warstwa.api.web.quote;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import pl.warstwa.api.application.quote.ModelLinks;
import pl.warstwa.api.application.quote.PrintRequestService;
import pl.warstwa.api.domain.common.CustomerLanguage;
import pl.warstwa.api.domain.inventory.FilamentMaterial;
import pl.warstwa.api.domain.quote.ModelPlate;
import pl.warstwa.api.domain.quote.PrintQuality;
import pl.warstwa.api.domain.quote.PrintQuote;
import pl.warstwa.api.domain.quote.PrintRequest;
import pl.warstwa.api.domain.quote.PrintRequestStatus;
import pl.warstwa.api.domain.quote.ShippingMethod;
import pl.warstwa.api.infrastructure.security.CurrentUser;
import pl.warstwa.api.infrastructure.security.Roles;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;

/** Zlecenia druku z plików klientów (dla pracowni) i cennik, z którego liczona jest wycena. */
@RestController
@RequestMapping("/api/v1")
public class PrintRequestController {

    private final PrintRequestService service;
    private final ModelLinks links;

    public PrintRequestController(PrintRequestService service, ModelLinks links) {
        this.service = service;
        this.links = links;
    }

    @GetMapping("/print-requests")
    @PreAuthorize(Roles.PRINT_REQUESTS)
    public List<PrintRequestResponse> list() {
        return service.ordered().stream().map(PrintRequestResponse::from).toList();
    }

    @GetMapping("/print-requests/{id}")
    @PreAuthorize(Roles.PRINT_REQUESTS)
    public PrintRequestResponse get(@PathVariable Long id) {
        return PrintRequestResponse.from(service.get(id));
    }

    /** Plik modelu do krajalnicy. Zawsze jako załącznik, nigdy do wyświetlenia w przeglądarce. */
    @GetMapping("/print-requests/{id}/model")
    @PreAuthorize(Roles.PRINT_REQUESTS)
    public ResponseEntity<byte[]> model(@PathVariable Long id) {
        PrintRequest request = service.get(id);
        byte[] model = service.model(id);
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment()
                        .filename(downloadName(request, model), StandardCharsets.UTF_8)
                        .build().toString())
                .body(model);
    }

    /**
     * Link do pliku ważny 15 minut, bez logowania: dla Bambu Studio ({@code bambustudio://open?file=…}),
     * które pobiera plik samo. Zwracamy ścieżkę; klient dokleja adres serwera, który widzi.
     */
    @PostMapping("/print-requests/{id}/model-link")
    @PreAuthorize(Roles.PRINT_REQUESTS)
    public ModelLinkResponse modelLink(@PathVariable Long id) {
        PrintRequest request = service.get(id);
        ModelLinks.Link link = links.create(request.getId());
        String name = downloadName(request, service.model(id));
        return new ModelLinkResponse("/api/v1/public/model-links/" + link.token() + "/"
                + java.net.URLEncoder.encode(name, StandardCharsets.UTF_8).replace("+", "%20"), name, link.expiresAt());
    }

    /** Numer zlecenia i nazwa pliku z rozszerzeniem zgodnym z zawartością (krajalnica rozpoznaje po nim format). */
    static String downloadName(PrintRequest request, byte[] model) {
        boolean zip = model.length > 4 && model[0] == 'P' && model[1] == 'K' && model[2] == 3 && model[3] == 4;
        String extension = zip ? ".3mf" : ".stl";
        String base = request.getFileName();
        int dot = base.lastIndexOf('.');
        if (dot > 0) {
            base = base.substring(0, dot);
        }
        return request.getNumber() + "-" + base + extension;
    }

    public record ModelLinkResponse(String path, String fileName, Instant expiresAt) {
    }

    @GetMapping("/print-requests/{id}/plates/{plate}/thumbnail")
    @PreAuthorize(Roles.PRINT_REQUESTS)
    public ResponseEntity<byte[]> plateThumbnail(@PathVariable Long id, @PathVariable int plate) {
        return PublicQuoteController.png(service.plateThumbnail(id, plate));
    }

    @PatchMapping("/print-requests/{id}/status")
    @PreAuthorize(Roles.PRINT_REQUESTS)
    public PrintRequestResponse changeStatus(@PathVariable Long id, @Valid @RequestBody StatusRequest request) {
        return PrintRequestResponse.from(service.changeStatus(id, request.status(), CurrentUser.username(), request.note()));
    }

    public record StatusRequest(@NotNull PrintRequestStatus status, @Size(max = 500) String note) {
    }

    /** Pełne dane zlecenia z rozbiciem kosztów: widzi je tylko pracownia. */
    public record PrintRequestResponse(Long id, String number, PrintRequestStatus status, Instant orderedAt,
                                       String customerName, String customerEmail, String customerPhone,
                                       ShippingMethod shippingMethod, String lockerCode, String address, String notes,
                                       String fileName, BigDecimal volumeCm3, double sizeX, double sizeY, double sizeZ,
                                       int triangles, FilamentMaterial material, PrintQuality quality, int infill,
                                       int quantity, String color, int scale, int parts, PrintQuote quote,
                                       BigDecimal shippingPrice,
                                       BigDecimal total, String staffNote, String statusChangedBy,
                                       Instant statusChangedAt, Instant paidAt, String discountCode,
                                       BigDecimal discountAmount, BigDecimal refundedAmount,
                                       CustomerLanguage language, Integer plate, String plateName, int plateCount,
                                       List<PlateInfo> plates) {

        static PrintRequestResponse from(PrintRequest r) {
            return new PrintRequestResponse(r.getId(), r.getNumber(), r.getStatus(), r.getOrderedAt(), r.getCustomerName(),
                    r.getCustomerEmail(), r.getCustomerPhone(), r.getShippingMethod(), r.getLockerCode(), r.getAddress(),
                    r.getNotes(), r.getFileName(), r.getGeometry().volumeCm3(), r.getGeometry().sizeX(),
                    r.getGeometry().sizeY(), r.getGeometry().sizeZ(), r.getGeometry().triangles(),
                    r.options().material(), r.options().quality(), r.options().infillPercent(), r.options().quantity(),
                    r.options().color(), r.options().scalePercent(), r.getGeometry().parts(), r.getQuote(),
                    r.getShippingPrice(), r.total(), r.getStaffNote(),
                    r.getStatusChangedBy(), r.getStatusChangedAt(), r.getPaidAt(),
                    r.getDiscountCode(), r.getDiscountAmount(), r.getRefundedAmount(),
                    r.getLanguage(), r.getPlate(), r.chosenPlate().map(ModelPlate::plateName).orElse(null),
                    r.getPlates().size(), r.getPlates().stream().map(PlateInfo::from).toList());
        }
    }

    /** Płyta projektu w zleceniu; {@code thumbnail}: czy jest podgląd pod {@code /plates/{number}/thumbnail}. */
    public record PlateInfo(int number, String name, int parts, boolean thumbnail) {

        static PlateInfo from(ModelPlate plate) {
            return new PlateInfo(plate.plateNumber(), plate.plateName(), plate.geometry().parts(), plate.hasThumbnail());
        }
    }
}
