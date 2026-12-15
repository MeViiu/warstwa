package pl.warstwa.app.domain;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;

import pl.warstwa.app.data.remote.dto.RefundRequest;
import pl.warstwa.app.data.session.StaffRole;

/** Formularz zwrotu, okresy raportu i to, kto widzi zwroty i raporty. */
public class RefundAndReportTest {

    private static final BigDecimal LEFT = new BigDecimal("79.16");

    private static Optional<String> check(String amount, String reason) {
        return new RefundForm(amount, reason, false, LEFT).validate();
    }

    @Test
    public void refundFormAcceptsPolishDecimalUpToWhatIsLeft() {
        assertFalse(check("79,16", "Rysa").isPresent());
        assertFalse(check("0,01", "Rysa").isPresent());
        assertEquals(new RefundRequest(new BigDecimal("12.50"), "Rysa", true),
                new RefundForm(" 12,50 ", "  Rysa ", true, LEFT).toRequest());
    }

    @Test
    public void refundFormRejectsWrongAmountsAndMissingReason() {
        assertEquals("Podaj kwotę zwrotu większą od zera", check("0", "Rysa").get());
        assertEquals("Podaj kwotę zwrotu większą od zera", check("abc", "Rysa").get());
        assertEquals("Podaj kwotę zwrotu większą od zera", check(null, "Rysa").get());
        assertEquals("Kwota może mieć najwyżej dwa miejsca po przecinku", check("1,005", "Rysa").get());
        assertEquals("Do zwrotu zostało najwyżej 79,16 zł", check("79,17", "Rysa").get());
        assertTrue(check("10", " ").get().startsWith("Podaj powód"));
        assertTrue(check("10", null).get().startsWith("Podaj powód"));
        assertEquals("Powód może mieć najwyżej 300 znaków", check("10", "x".repeat(301)).get());
        assertFalse(check("10", "x".repeat(300)).isPresent());
        assertEquals("Do zwrotu zostało najwyżej 0,00 zł", new RefundForm("1", "Rysa", false, null).validate().get());
    }

    @Test
    public void reportPeriodsCountWholeDaysFromToday() {
        LocalDate today = LocalDate.of(2026, 3, 6);

        assertEquals(LocalDate.of(2026, 2, 28), ReportPeriod.LAST_7_DAYS.from(today));
        assertEquals(LocalDate.of(2026, 2, 5), ReportPeriod.LAST_30_DAYS.from(today));
        assertEquals(today, ReportPeriod.LAST_30_DAYS.to(today));
        assertEquals(LocalDate.of(2026, 3, 1), ReportPeriod.THIS_MONTH.from(today));
        assertEquals(LocalDate.of(2026, 2, 1), ReportPeriod.PREVIOUS_MONTH.from(today));
        assertEquals(LocalDate.of(2026, 2, 28), ReportPeriod.PREVIOUS_MONTH.to(today));
        assertEquals("Poprzedni miesiąc", ReportPeriod.PREVIOUS_MONTH.label());
    }

    @Test
    public void onlyManagementRefundsAndSeesReports() {
        for (StaffRole role : StaffRole.values()) {
            boolean management = role == StaffRole.OWNER || role == StaffRole.MANAGER;
            assertEquals(role.name(), management, role.canRefund());
            assertEquals(role.name(), management, role.canSeeReports());
        }
    }
}
