package pl.warstwa.shop.catalog;

import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.Locale;

/** Ceny w formacie języka strony: „1 234,50 zł” po polsku, „PLN 1,234.50” po angielsku. */
@Component("prices")
public class Prices {

    private static final String PATTERN = "#,##0.00";

    public String format(BigDecimal amount, Locale locale) {
        if ("en".equals(locale.getLanguage())) {
            return "PLN " + new DecimalFormat(PATTERN, DecimalFormatSymbols.getInstance(Locale.UK)).format(amount);
        }
        DecimalFormatSymbols polish = new DecimalFormatSymbols();
        polish.setDecimalSeparator(',');
        polish.setGroupingSeparator(' ');
        return new DecimalFormat(PATTERN, polish).format(amount) + " zł";
    }
}
