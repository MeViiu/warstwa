package pl.warstwa.shop.web;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.context.MessageSource;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.ui.ModelMap;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.client.RestClientException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.servlet.ModelAndView;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import pl.warstwa.shop.cart.Cart;
import pl.warstwa.shop.cart.ProductNotFoundException;
import pl.warstwa.shop.catalog.ImageNotFoundException;

import java.util.Locale;

@ControllerAdvice
public class ShopControllerAdvice {

    private final Cart cart;
    private final MessageSource messages;

    public ShopControllerAdvice(Cart cart, MessageSource messages) {
        this.cart = cart;
        this.messages = messages;
    }

    @ModelAttribute
    public void commonModel(ModelMap model, HttpServletRequest request, Locale locale) {
        ShopPageModel.fill(model, request, locale, cart);
    }

    /** Serwer Warstwa nie odpowiada: klient widzi spokojny komunikat zamiast błędu technicznego. */
    @ExceptionHandler(RestClientException.class)
    public ModelAndView serverUnavailable(HttpServletRequest request, Locale locale) {
        return page("unavailable", HttpStatus.SERVICE_UNAVAILABLE, request, locale);
    }

    @ExceptionHandler(ProductNotFoundException.class)
    public ModelAndView productNotFound(HttpServletRequest request, Locale locale) {
        return page("not-found", HttpStatus.NOT_FOUND, request, locale);
    }

    /** Brak zdjęcia: sama odpowiedź 404, bez strony (to żądanie obrazka, nie strony). */
    @ExceptionHandler(ImageNotFoundException.class)
    public ResponseEntity<Void> imageNotFound() {
        return ResponseEntity.notFound().build();
    }

    /** Plik większy niż 50 MB: wracamy do formularza wyceny z wyjaśnieniem. */
    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public String uploadTooLarge(HttpServletRequest request, Locale locale, RedirectAttributes redirect) {
        String lang = request.getRequestURI().startsWith("/en/") ? "en" : "pl";
        redirect.addFlashAttribute("problem", messages.getMessage("print.error.tooLarge", null, locale));
        return "redirect:/" + lang + "/print";
    }

    private ModelAndView page(String view, HttpStatus status, HttpServletRequest request, Locale locale) {
        ModelAndView page = new ModelAndView(view, status);
        ShopPageModel.fill(page.getModelMap(), request, locale, cart);
        return page;
    }
}
