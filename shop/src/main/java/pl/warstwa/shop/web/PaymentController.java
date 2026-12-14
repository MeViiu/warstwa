package pl.warstwa.shop.web;

import org.springframework.context.MessageSource;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import pl.warstwa.shop.cart.ProductNotFoundException;
import pl.warstwa.shop.payment.PaymentClient;
import pl.warstwa.shop.payment.PaymentClient.PaymentView;
import pl.warstwa.shop.payment.PaymentNotFoundException;
import pl.warstwa.shop.payment.PaymentRejectedException;

import java.util.Locale;

/**
 * Powrót z płatności (stan: opłacona, czeka na potwierdzenie, nieudana), ponowienie płatności
 * i testowa strona płatności na własnym komputerze.
 */
@Controller
public class PaymentController {

    /** Losowy identyfikator UUID nadany przez serwer; inne wartości nie trafiają nawet do serwera. */
    private static final String PUBLIC_ID = "{publicId:[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}}";

    private final PaymentClient payments;
    private final MessageSource messages;

    public PaymentController(PaymentClient payments, MessageSource messages) {
        this.payments = payments;
        this.messages = messages;
    }

    @GetMapping("/{lang:pl|en}/pay/" + PUBLIC_ID)
    public String result(@PathVariable String publicId, Model model) {
        model.addAttribute("payment", view(publicId));
        return "pay";
    }

    /** Ponowienie nieudanej płatności za zamówienie (zlecenie druku opłaca się ze strony śledzenia). */
    @PostMapping("/{lang:pl|en}/pay/" + PUBLIC_ID + "/retry")
    public String retry(@PathVariable String lang, @PathVariable String publicId, RedirectAttributes redirect,
                        Locale locale) {
        PaymentView payment = view(publicId);
        if (payment.forPrint()) {
            return "redirect:/" + lang + "/track";
        }
        try {
            return "redirect:" + payments.payOrder(payment.reference(), lang).redirectUrl();
        } catch (PaymentRejectedException e) {
            redirect.addFlashAttribute("problem", messages.getMessage("pay.rejected", new Object[]{e.getMessage()}, locale));
            return "redirect:/" + lang + "/pay/" + publicId;
        }
    }

    @GetMapping("/{lang:pl|en}/pay/" + PUBLIC_ID + "/sandbox")
    public String sandbox(@PathVariable String publicId, Model model) {
        PaymentView payment = view(publicId);
        if (!payment.sandbox()) {
            throw new ProductNotFoundException(publicId);
        }
        model.addAttribute("payment", payment);
        return "pay-sandbox";
    }

    @PostMapping("/{lang:pl|en}/pay/" + PUBLIC_ID + "/sandbox")
    public String sandboxResult(@PathVariable String lang, @PathVariable String publicId,
                                @RequestParam boolean paid) {
        try {
            payments.sandbox(publicId, paid);
        } catch (PaymentNotFoundException e) {
            throw new ProductNotFoundException(publicId);
        }
        return "redirect:/" + lang + "/pay/" + publicId;
    }

    private PaymentView view(String publicId) {
        try {
            return payments.status(publicId);
        } catch (PaymentNotFoundException e) {
            throw new ProductNotFoundException(publicId);
        }
    }
}
