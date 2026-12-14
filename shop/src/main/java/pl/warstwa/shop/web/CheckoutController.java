package pl.warstwa.shop.web;

import jakarta.validation.Valid;
import org.springframework.context.MessageSource;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import pl.warstwa.shop.cart.Cart;
import pl.warstwa.shop.cart.CartRejectedException;
import pl.warstwa.shop.cart.CartService;
import pl.warstwa.shop.cart.CartView;
import pl.warstwa.shop.cart.CheckoutForm;
import pl.warstwa.shop.cart.CheckoutService;
import pl.warstwa.shop.catalog.OrderRejectedException;
import pl.warstwa.shop.catalog.PlacedOrder;
import pl.warstwa.shop.payment.PaymentClient;
import pl.warstwa.shop.payment.PaymentRejectedException;

import java.util.Locale;

@Controller
public class CheckoutController {

    private final Cart cart;
    private final CartService cartService;
    private final CheckoutService checkoutService;
    private final MessageSource messages;
    private final PaymentClient payments;

    public CheckoutController(Cart cart, CartService cartService, CheckoutService checkoutService, MessageSource messages,
                              PaymentClient payments) {
        this.cart = cart;
        this.cartService = cartService;
        this.checkoutService = checkoutService;
        this.messages = messages;
        this.payments = payments;
    }

    @GetMapping("/{lang:pl|en}/checkout")
    public String form(@PathVariable String lang, Model model) {
        CartView view = cartService.view(cart);
        if (view.isEmpty()) {
            return "redirect:/" + lang + "/cart";
        }
        model.addAttribute("form", new CheckoutForm());
        model.addAttribute("cart", view);
        return "checkout";
    }

    @PostMapping("/{lang:pl|en}/checkout")
    public String submit(@PathVariable String lang, @Valid @ModelAttribute("form") CheckoutForm form, BindingResult errors,
                         Locale locale, Model model, RedirectAttributes redirect) {
        if (errors.hasErrors()) {
            model.addAttribute("cart", cartService.view(cart));
            return "checkout";
        }
        try {
            PlacedOrder order = checkoutService.place(cart, form, locale);
            try {
                // Od razu do płatności; po niej klient wraca na stronę z wynikiem.
                return "redirect:" + payments.payOrder(order.number(), lang).redirectUrl();
            } catch (PaymentRejectedException e) {
                // Płatności online są wyłączone: zamówienie i tak przyjęte, płatność ustalimy z klientem.
                redirect.addFlashAttribute("order", order);
                return "redirect:/" + lang + "/thanks";
            }
        } catch (CartRejectedException e) {
            redirect.addFlashAttribute("problem", messages.getMessage(e.messageKey(), e.messageArgs(), locale));
            return "redirect:/" + lang + "/cart";
        } catch (OrderRejectedException e) {
            model.addAttribute("problem", messages.getMessage("checkout.rejected", new Object[]{e.getMessage()}, locale));
            model.addAttribute("cart", cartService.view(cart));
            return "checkout";
        }
    }

    @GetMapping("/{lang:pl|en}/thanks")
    public String thanks(@PathVariable String lang, Model model) {
        return model.containsAttribute("order") ? "thanks" : "redirect:/" + lang + "/";
    }
}
