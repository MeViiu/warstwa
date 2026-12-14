package pl.warstwa.shop.web;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.ui.ModelMap;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.client.RestClientException;
import org.springframework.web.servlet.ModelAndView;

import java.util.Locale;

@ControllerAdvice
public class ShopControllerAdvice {

    @ModelAttribute
    public void commonModel(ModelMap model, HttpServletRequest request, Locale locale) {
        ShopPageModel.fill(model, request, locale);
    }

    /** Serwer Warstwa nie odpowiada: klient widzi spokojny komunikat zamiast błędu technicznego. */
    @ExceptionHandler(RestClientException.class)
    public ModelAndView serverUnavailable(HttpServletRequest request, Locale locale) {
        return page("unavailable", HttpStatus.SERVICE_UNAVAILABLE, request, locale);
    }

    private ModelAndView page(String view, HttpStatus status, HttpServletRequest request, Locale locale) {
        ModelAndView page = new ModelAndView(view, status);
        ShopPageModel.fill(page.getModelMap(), request, locale);
        return page;
    }
}
