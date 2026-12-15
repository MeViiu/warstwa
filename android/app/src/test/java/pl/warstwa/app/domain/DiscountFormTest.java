package pl.warstwa.app.domain;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.math.BigDecimal;
import java.util.Optional;

import pl.warstwa.app.data.remote.dto.DiscountDto;
import pl.warstwa.app.data.remote.dto.DiscountRequest;

public class DiscountFormTest {

    private static DiscountForm form(String code, int type, String value, String min, String uses, String from, String until) {
        return new DiscountForm(code, " Lato ", type, value, 2, min, uses, from, until, true);
    }

    @Test
    public void validFormBuildsRequest() {
        DiscountRequest request = form(" lato-10 ", 0, "10", "50,5", "100", "2026-06-01", "2026-08-31").toRequest();

        assertEquals("LATO-10", request.code());
        assertEquals("PERCENT", request.type());
        assertEquals("PRINT", request.scope());
        assertEquals(new BigDecimal("50.5"), request.minOrderValue());
        assertEquals(Integer.valueOf(100), request.maxUses());
        assertEquals("Lato", request.description());
        assertFalse(form("LATO-10", 1, "20", "", "", "", "").validate().isPresent());
        assertNull(form("LATO-10", 1, "20", "", "", "", "").toRequest().maxUses());
    }

    @Test
    public void sameRulesAsServer() {
        assertTrue(form("a b", 0, "10", "", "", "", "").validate().get().startsWith("Kod"));
        assertEquals(Optional.of("Rabat procentowy może wynosić najwyżej 90%"), form("LATO", 0, "95", "", "", "", "").validate());
        assertTrue(form("LATO", 1, "0", "", "", "", "").validate().isPresent());
        assertTrue(form("LATO", 1, "5", "-1", "", "", "").validate().isPresent());
        assertTrue(form("LATO", 1, "5", "", "0", "", "").validate().isPresent());
        assertTrue(form("LATO", 1, "5", "", "", "31.12.2026", "").validate().get().contains("RRRR-MM-DD"));
        assertTrue(form("LATO", 1, "5", "", "", "2026-12-31", "2026-01-01").validate().get().contains("wcześniejsza"));
    }

    @Test
    public void listLabelsDescribeTheCode() {
        DiscountDto percent = new DiscountDto(1, "LATO-10", null, "PERCENT", new BigDecimal("10"), "SHOP",
                new BigDecimal("50"), 100, 3, null, "2026-08-31", true);
        DiscountDto amount = new DiscountDto(2, "DRUK-20", null, "AMOUNT", new BigDecimal("20"), "ALL", null, null, 7,
                null, null, false);

        assertEquals("10%", percent.valueLabel());
        assertEquals("sklep · od 50,00 zł · do 2026-08-31", percent.conditionsLabel());
        assertEquals("Użyto 3 z 100", percent.usageLabel());
        assertEquals("20,00 zł", amount.valueLabel());
        assertEquals("Użyto 7 razy", amount.usageLabel());
        assertEquals(1, DiscountForm.typeIndexOf(amount));
        assertEquals(1, DiscountForm.scopeIndexOf(percent));
    }
}
