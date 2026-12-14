package pl.warstwa.api.web.discount;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import pl.warstwa.api.application.common.SoftDeleteCrudService;
import pl.warstwa.api.application.discount.DiscountService;
import pl.warstwa.api.domain.discount.DiscountCode;
import pl.warstwa.api.domain.discount.DiscountScope;
import pl.warstwa.api.domain.discount.DiscountTerms;
import pl.warstwa.api.domain.discount.DiscountType;
import pl.warstwa.api.infrastructure.security.Roles;
import pl.warstwa.api.web.common.TrashableController;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

/** Kody rabatowe dla kierownictwa; kosz jak przy innych zasobach. */
@RestController
@RequestMapping("/api/v1/discount-codes")
public class DiscountCodeController extends TrashableController<DiscountCode, DiscountCodeController.DiscountResponse> {

    private final DiscountService service;

    public DiscountCodeController(DiscountService service) {
        this.service = service;
    }

    @GetMapping
    @PreAuthorize(Roles.PRICING)
    public List<DiscountResponse> list() {
        return service.findActive().stream().map(this::toResponse).toList();
    }

    @PostMapping
    @PreAuthorize(Roles.PRICING)
    @ResponseStatus(HttpStatus.CREATED)
    public DiscountResponse create(@Valid @RequestBody DiscountRequest request) {
        return toResponse(service.create(request.toTerms()));
    }

    @PutMapping("/{id}")
    @PreAuthorize(Roles.PRICING)
    public DiscountResponse update(@PathVariable Long id, @Valid @RequestBody DiscountRequest request) {
        return toResponse(service.update(id, request.toTerms()));
    }

    @Override
    protected SoftDeleteCrudService<DiscountCode> service() {
        return service;
    }

    @Override
    protected DiscountResponse toResponse(DiscountCode code) {
        DiscountTerms t = code.terms();
        return new DiscountResponse(code.getId(), t.code(), t.description(), t.type(), t.value(), t.scope(),
                t.minOrderValue(), t.maxUses(), code.getUsedCount(), t.validFrom(), t.validUntil(), t.active(),
                code.getDeletedAt());
    }

    public record DiscountRequest(@NotBlank @Size(max = 30) String code, @Size(max = 120) String description,
                                  @NotNull DiscountType type, @NotNull BigDecimal value, DiscountScope scope,
                                  BigDecimal minOrderValue, Integer maxUses, LocalDate validFrom, LocalDate validUntil,
                                  boolean active) {

        DiscountTerms toTerms() {
            return new DiscountTerms(code, description, type, value, scope, minOrderValue, maxUses, validFrom,
                    validUntil, active);
        }
    }

    public record DiscountResponse(Long id, String code, String description, DiscountType type, BigDecimal value,
                                   DiscountScope scope, BigDecimal minOrderValue, Integer maxUses, int usedCount,
                                   LocalDate validFrom, LocalDate validUntil, boolean active, Instant deletedAt) {
    }
}
