package pl.warstwa.app.domain;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

import pl.warstwa.app.data.remote.dto.PricingDto;
import pl.warstwa.app.data.remote.dto.PrintRequestDto;
import pl.warstwa.app.data.session.StaffRole;

public class PrintJobsTest {

    private static PricingDto pricing() {
        Map<String, BigDecimal> filament = new LinkedHashMap<>();
        filament.put("PLA", new BigDecimal("90.00"));
        filament.put("PETG", new BigDecimal("95"));
        Map<String, BigDecimal> shipping = new HashMap<>();
        shipping.put("PARCEL_LOCKER", new BigDecimal("14.99"));
        shipping.put("COURIER", new BigDecimal("19.99"));
        shipping.put("PICKUP", BigDecimal.ZERO);
        return new PricingDto(filament, new BigDecimal("1.10"), 150, new BigDecimal("2.50"), new BigDecimal("60"), 15,
                new BigDecimal("35"), new BigDecimal("25"), new BigDecimal("12"), new BigDecimal("10"), 256, 256, 256,
                shipping, new BigDecimal("200"), 3);
    }

    @Test
    public void pricingRoundTripsThroughForm() {
        PricingForm form = PricingForm.from(pricing());

        assertEquals("90", form.value("filament.PLA"));
        assertEquals("", form.value("filament.ABS"));
        assertEquals("1,1", form.value("energyPricePerKwh"));
        assertEquals("14,99", form.value("shipping.PARCEL_LOCKER"));
        assertFalse(form.validate().isPresent());
        PricingDto back = form.toDto();
        assertEquals(new BigDecimal("1.1"), back.energyPricePerKwh());
        assertEquals(2, back.pricePerKg().size());
        assertEquals(150, back.printerPowerWatts());
        assertEquals(3, back.printerCount());
        assertEquals(new BigDecimal("200"), back.freeShippingFrom());
    }

    @Test
    public void pricingFormRejectsMissingAndInvalidValues() {
        Map<String, String> values = new HashMap<>();
        PricingForm.FIELDS.forEach(field -> values.put(field.key(), PricingForm.from(pricing()).value(field.key())));

        values.put("marginPercent", "");
        assertEquals(Optional.of("Uzupełnij pole: Marża (%)"), new PricingForm(values).validate());
        values.put("marginPercent", "-5");
        assertTrue(new PricingForm(values).validate().get().startsWith("Podaj liczbę 0 lub większą"));
        values.put("marginPercent", "35");
        values.put("printerPowerWatts", "150,5");
        assertTrue(new PricingForm(values).validate().get().startsWith("Podaj liczbę całkowitą"));
        values.put("printerPowerWatts", "150");
        values.put("gramsPerHour", "0");
        assertEquals(Optional.of("Wydajność drukarki musi być większa od zera"), new PricingForm(values).validate());
        values.put("gramsPerHour", "12");
        values.put("filament.PLA", "");
        values.put("filament.PETG", " ");
        assertEquals(Optional.of("Podaj cenę przynajmniej jednego filamentu"), new PricingForm(values).validate());
        values.put("freeShippingFrom", "");
        values.put("filament.TPU", "150");
        assertFalse(new PricingForm(values).validate().isPresent());
        assertNull(new PricingForm(values).toDto().freeShippingFrom());
    }

    @Test
    public void statusesFollowServerRules() {
        assertEquals(Arrays.asList(PrintJobStatus.ACCEPTED, PrintJobStatus.REJECTED, PrintJobStatus.CANCELLED),
                PrintJobStatus.NEW.allowedNext());
        assertEquals(Arrays.asList(PrintJobStatus.SHIPPED, PrintJobStatus.CANCELLED), PrintJobStatus.PRINTING.allowedNext());
        assertTrue(PrintJobStatus.SHIPPED.allowedNext().isEmpty());
        assertTrue(PrintJobStatus.REJECTED.needsNote());
        assertFalse(PrintJobStatus.ACCEPTED.needsNote());
        assertEquals(PrintJobStatus.UNKNOWN, PrintJobStatus.fromName("DRAFT"));
        assertEquals("Rozpocznij druk", PrintJobStatus.PRINTING.actionLabel());
    }

    @Test
    public void requestDescribesOptionsAndDelivery() {
        PrintRequestDto request = new PrintRequestDto(1, "D-2611-0001", "NEW", null, "Anna", "anna@example.com", null,
                "PARCEL_LOCKER", "WAW01M", null, null, "smok.stl", new BigDecimal("125"), 50, 50, 50, 12, "PETG", "FINE",
                20, 2, "czarny", 150, 2, null, new BigDecimal("14.99"), new BigDecimal("94.15"), null, null, null, "2026-11-07T10:00:00Z", null, null, "EN",
                2, "Obudowa", 3, Arrays.asList(new PrintRequestDto.PlateInfo(1, "Podstawki", 2, true),
                        new PrintRequestDto.PlateInfo(2, "Obudowa", 1, true),
                        new PrintRequestDto.PlateInfo(3, null, 1, false)));

        assertEquals("PETG · 2 szt. · 20% · Dokładna 0,12 mm · skala 150% · 2 części · płyta 2 · czarny",
                request.optionsSummary());
        assertTrue(request.singlePlate());
        assertEquals("Płyta 2: Obudowa (z 3 w projekcie)", request.plateLabel());
        assertEquals(1, request.platesToPrint().size());
        assertEquals(2, request.thumbnailsToShow().get(0).number());
        assertTrue(withPlate(null, null, 3).platesToPrint().isEmpty());
        assertEquals("Paczkomat WAW01M", request.deliveryLabel());
        assertEquals(PrintJobStatus.NEW, request.jobStatus());
        assertTrue(request.paid());
        assertTrue(request.inEnglish());
    }

    @Test
    public void plateLabelsForWholeFilesAndProjects() {
        assertEquals("Cały plik", withPlate(null, null, 0).plateLabel());
        assertEquals("Wszystkie płyty (3)", withPlate(null, null, 3).plateLabel());
        assertEquals("Płyta 1 (z 2 w projekcie)", withPlate(1, " ", 2).plateLabel());
        assertEquals("Płyta 1", withPlate(1, null, 1).plateLabel());
        assertFalse(withPlate(null, null, 3).singlePlate());
    }

    private static PrintRequestDto withPlate(Integer plate, String name, int count) {
        return new PrintRequestDto(1, "D-1", "NEW", null, "Anna", "a@example.com", null, "PICKUP", null, null, null,
                "p.3mf", BigDecimal.ONE, 1, 1, 1, 12, "PLA", "STANDARD", 20, 1, null, 100, 1, null, BigDecimal.ZERO,
                BigDecimal.ONE, null, null, null, null, null, null, null, plate, name, count, null);
    }

    @Test
    public void rolesMatchServerAccess() {
        assertTrue(StaffRole.OPERATOR.canHandlePrintJobs());
        assertTrue(StaffRole.SALES.canHandlePrintJobs());
        assertFalse(StaffRole.WAREHOUSE.canHandlePrintJobs());
        assertTrue(StaffRole.MANAGER.canEditPricing());
        assertFalse(StaffRole.OPERATOR.canEditPricing());
    }
}
