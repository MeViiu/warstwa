package pl.warstwa.shop.print;

import org.springframework.context.MessageSource;
import org.springframework.stereotype.Component;
import pl.warstwa.shop.catalog.Prices;
import pl.warstwa.shop.print.PrintModels.QuoteView;

import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

/** Teksty wyceny w języku strony: te same dla szablonu i dla odświeżania na żywo. */
@Component("quoteTexts")
public class QuoteTexts {

    private final Prices prices;
    private final MessageSource messages;

    public QuoteTexts(Prices prices, MessageSource messages) {
        this.prices = prices;
        this.messages = messages;
    }

    public String size(QuoteView quote, Locale locale) {
        DecimalFormat format = decimal(locale, "0.0");
        return format.format(quote.sizeX()) + " × " + format.format(quote.sizeY()) + " × " + format.format(quote.sizeZ()) + " mm";
    }

    public String volume(QuoteView quote, Locale locale) {
        return decimal(locale, "#,##0.0").format(quote.volumeCm3()) + " cm³";
    }

    public String grams(QuoteView quote, Locale locale) {
        return "~" + decimal(locale, "#,##0.0").format(quote.quote().gramsPerPiece()) + " g";
    }

    public String ready(QuoteView quote, Locale locale) {
        Integer days = quote.quote().readyInDays();
        return days == null ? "" : messages.getMessage("quote.readyDays", new Object[]{days}, locale);
    }

    public LiveQuote live(QuoteView quote, Locale locale) {
        Map<String, String> totals = new LinkedHashMap<>();
        Map<String, String> shipping = new LinkedHashMap<>();
        for (String method : PrintModels.SHIPPING_METHODS) {
            totals.put(method, prices.format(quote.totalWith(method), locale));
            BigDecimal delivery = quote.shippingFor(method);
            shipping.put(method, delivery == null || delivery.signum() == 0
                    ? messages.getMessage("shipping.free", null, locale) : prices.format(delivery, locale));
        }
        Map<String, String> alternatives = new LinkedHashMap<>();
        if (quote.alternatives() != null) {
            quote.alternatives().forEach((material, price) -> alternatives.put(material, prices.format(price, locale)));
        }
        return new LiveQuote(prices.format(quote.quote().price(), locale),
                messages.getMessage("quote.unit", new Object[]{prices.format(quote.quote().unitPrice(), locale)}, locale),
                messages.getMessage("quote.priceFor", new Object[]{quote.quantity()}, locale),
                size(quote, locale), volume(quote, locale), grams(quote, locale), "~" + quote.printTime(),
                ready(quote, locale), quote.quote().minimumApplied(), quote.material(), totals, shipping, alternatives,
                quote.cheapestMaterial(), String.valueOf(quote.parts()));
    }

    /** Opis płyty do wyboru, np. „2 części · 60,0 × 20,0 × 10,0 mm”. */
    public String plateDetails(PrintModels.Plate plate, Locale locale) {
        DecimalFormat format = decimal(locale, "0.0");
        return messages.getMessage("quote.plate.parts", new Object[]{plate.parts()}, locale) + " · "
                + format.format(plate.sizeX()) + " × " + format.format(plate.sizeY()) + " × "
                + format.format(plate.sizeZ()) + " mm";
    }

    /** „Płyta 2” albo „Płyta 2: Obudowa”, gdy projekt nadał jej nazwę. */
    public String plateTitle(PrintModels.Plate plate, Locale locale) {
        return plate.name() == null || plate.name().isBlank()
                ? messages.getMessage("quote.plate", new Object[]{plate.number()}, locale)
                : messages.getMessage("quote.plate.named", new Object[]{plate.number(), plate.name()}, locale);
    }

    private static DecimalFormat decimal(Locale locale, String pattern) {
        DecimalFormatSymbols symbols = DecimalFormatSymbols.getInstance("en".equals(locale.getLanguage()) ? Locale.UK : locale);
        if (!"en".equals(locale.getLanguage())) {
            symbols.setDecimalSeparator(',');
            symbols.setGroupingSeparator(' ');
        }
        return new DecimalFormat(pattern, symbols);
    }
}
