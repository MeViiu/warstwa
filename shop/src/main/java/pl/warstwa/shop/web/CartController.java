package pl.warstwa.shop.web;

import org.springframework.context.MessageSource;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.web.util.UriUtils;
import pl.warstwa.shop.cart.Cart;
import pl.warstwa.shop.cart.CartRejectedException;
import pl.warstwa.shop.cart.CartService;
import pl.warstwa.shop.catalog.CatalogProduct;
import pl.warstwa.shop.catalog.DiscountRejectedException;

import java.nio.charset.StandardCharsets;
import java.util.Locale;

@Controller
public class CartController {

    /** Dłuższego napisu nie ma sensu nawet sprawdzać: serwer przyjmuje najwyżej 40 znaków. */
    private static final int MAX_TEXT_PARAM = 200;

    private final Cart cart;
    private final CartService cartService;
    private final MessageSource messages;

    public CartController(Cart cart, CartService cartService, MessageSource messages) {
        this.cart = cart;
        this.cartService = cartService;
        this.messages = messages;
    }

    @GetMapping("/{lang:pl|en}/cart")
    public String view(Model model) {
        model.addAttribute("cart", cartService.view(cart));
        model.addAttribute("cartCount", cart.itemCount());
        return "cart";
    }

    @PostMapping("/{lang:pl|en}/cart/add")
    public String add(@PathVariable String lang, @RequestParam String sku, @RequestParam(defaultValue = "1") int quantity,
                      @RequestParam(required = false) String personalization, @RequestParam(required = false) String back,
                      Locale locale, RedirectAttributes redirect) {
        if (personalization != null && personalization.length() > MAX_TEXT_PARAM) {
            redirect.addFlashAttribute("problem", messages.getMessage("cart.personalization.characters", null, locale));
            return "redirect:/" + lang + "/p/" + UriUtils.encodePathSegment(sku, StandardCharsets.UTF_8);
        }
        try {
            CatalogProduct product = cartService.add(cart, sku, personalization, quantity);
            redirect.addFlashAttribute("notice",
                    messages.getMessage("cart.added", new Object[]{product.displayName(locale)}, locale));
        } catch (CartRejectedException e) {
            redirect.addFlashAttribute("problem", messages.getMessage(e.messageKey(), e.messageArgs(), locale));
        }
        return "redirect:" + SafeRedirects.localPath(back)
                .orElse("/" + lang + "/p/" + UriUtils.encodePathSegment(sku, StandardCharsets.UTF_8));
    }

    @PostMapping("/{lang:pl|en}/cart/discount")
    public String applyDiscount(@PathVariable String lang, @RequestParam(defaultValue = "") String code, Locale locale,
                                RedirectAttributes redirect) {
        if (code.isBlank() || code.length() > 30) {
            redirect.addFlashAttribute("problem", messages.getMessage("cart.discount.empty", null, locale));
            return "redirect:/" + lang + "/cart";
        }
        try {
            cartService.applyDiscountCode(cart, code);
            redirect.addFlashAttribute("notice", messages.getMessage("cart.discount.applied", null, locale));
        } catch (DiscountRejectedException e) {
            redirect.addFlashAttribute("problem", e.getMessage());
        } catch (CartRejectedException e) {
            redirect.addFlashAttribute("problem", messages.getMessage(e.messageKey(), e.messageArgs(), locale));
        }
        return "redirect:/" + lang + "/cart";
    }

    @PostMapping("/{lang:pl|en}/cart/discount/remove")
    public String removeDiscount(@PathVariable String lang) {
        cart.useDiscountCode(null);
        return "redirect:/" + lang + "/cart";
    }

    @PostMapping("/{lang:pl|en}/cart/update")
    public String update(@PathVariable String lang, @RequestParam String sku,
                         @RequestParam(required = false) String personalization, @RequestParam int quantity,
                         Locale locale, RedirectAttributes redirect) {
        try {
            cartService.update(cart, new Cart.Item(sku, personalization), quantity);
        } catch (CartRejectedException e) {
            redirect.addFlashAttribute("problem", messages.getMessage(e.messageKey(), e.messageArgs(), locale));
        }
        return "redirect:/" + lang + "/cart";
    }

    @PostMapping("/{lang:pl|en}/cart/remove")
    public String remove(@PathVariable String lang, @RequestParam String sku,
                         @RequestParam(required = false) String personalization) {
        cart.remove(new Cart.Item(sku, personalization));
        return "redirect:/" + lang + "/cart";
    }
}
