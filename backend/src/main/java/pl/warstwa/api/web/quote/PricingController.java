package pl.warstwa.api.web.quote;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import pl.warstwa.api.application.quote.PricingService;
import pl.warstwa.api.domain.quote.PricingValues;
import pl.warstwa.api.infrastructure.security.Roles;

/** Cennik wydruków i dostawy: odczyt i zmiana stawek przez właściciela lub kierownika. */
@RestController
@RequestMapping("/api/v1/pricing")
public class PricingController {

    private final PricingService pricing;

    public PricingController(PricingService pricing) {
        this.pricing = pricing;
    }

    @GetMapping
    @PreAuthorize(Roles.PRICING)
    public PricingValues current() {
        return pricing.current();
    }

    @PutMapping
    @PreAuthorize(Roles.PRICING)
    public PricingValues update(@RequestBody PricingValues values) {
        return pricing.update(values);
    }
}
