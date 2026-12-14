package pl.warstwa.shop.web;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import pl.warstwa.shop.cart.ProductNotFoundException;
import pl.warstwa.shop.catalog.CatalogClient;
import pl.warstwa.shop.catalog.CatalogFilter;
import pl.warstwa.shop.catalog.CatalogProduct;
import pl.warstwa.shop.catalog.CatalogQuery;
import pl.warstwa.shop.catalog.CatalogSort;
import pl.warstwa.shop.catalog.Showcase;

import java.time.Clock;
import java.util.List;
import java.util.Locale;

@Controller
public class CatalogController {

    private final CatalogClient catalog;
    private final Clock clock;

    public CatalogController(CatalogClient catalog, Clock clock) {
        this.catalog = catalog;
        this.clock = clock;
    }

    /** Wejście na sam adres sklepu: polski albo angielski według języka przeglądarki. */
    @GetMapping("/")
    public String root(HttpServletRequest request) {
        return "en".equals(request.getLocale().getLanguage()) ? "redirect:/en/" : "redirect:/pl/";
    }

    @GetMapping({"/{lang:pl|en}", "/{lang:pl|en}/"})
    public String home(Locale locale, Model model) {
        List<CatalogProduct> products = catalog.products();
        model.addAttribute("featured", Showcase.featured(products, locale));
        model.addAttribute("newest", Showcase.newest(products, locale));
        model.addAttribute("categories", Showcase.categories(products));
        model.addAttribute("productCount", products.size());
        model.addAttribute("query", CatalogQuery.all());
        model.addAttribute("now", clock.instant());
        return "home";
    }

    @GetMapping("/{lang:pl|en}/catalog")
    public String catalog(@RequestParam(required = false) String q,
                          @RequestParam(required = false) String category,
                          @RequestParam(required = false) String material,
                          @RequestParam(required = false) String availability,
                          @RequestParam(required = false) String min,
                          @RequestParam(required = false) String max,
                          @RequestParam(required = false) String sort,
                          @RequestParam(required = false) String page,
                          Locale locale, Model model) {
        CatalogQuery query = CatalogQuery.of(q, category, material, availability, min, max, sort, page);
        model.addAttribute("query", query);
        model.addAttribute("result", query.apply(catalog.products(), locale));
        model.addAttribute("availabilities", CatalogFilter.values());
        model.addAttribute("sorts", CatalogSort.values());
        model.addAttribute("now", clock.instant());
        return "catalog";
    }

    @GetMapping("/{lang:pl|en}/p/{sku}")
    public String product(@PathVariable String sku, Locale locale, Model model) {
        List<CatalogProduct> products = catalog.products();
        CatalogProduct product = products.stream().filter(candidate -> candidate.sku().equalsIgnoreCase(sku))
                .findFirst().orElseThrow(() -> new ProductNotFoundException(sku));
        model.addAttribute("product", product);
        model.addAttribute("related", Showcase.related(product, products, locale));
        model.addAttribute("query", CatalogQuery.all());
        model.addAttribute("now", clock.instant());
        return "product";
    }
}
