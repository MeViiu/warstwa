package pl.warstwa.shop.web;

import jakarta.validation.Valid;
import org.springframework.context.MessageSource;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import pl.warstwa.shop.payment.PaymentClient;
import pl.warstwa.shop.payment.PaymentNotFoundException;
import pl.warstwa.shop.payment.PaymentRejectedException;
import pl.warstwa.shop.print.PrintClient;
import pl.warstwa.shop.print.PrintModels;
import pl.warstwa.shop.print.PrintModels.OrderedPrint;
import pl.warstwa.shop.print.PrintModels.QuoteView;
import pl.warstwa.shop.print.PrintOrderForm;
import pl.warstwa.shop.cart.CheckoutService;
import pl.warstwa.shop.print.PrintQuotes;
import pl.warstwa.shop.print.QuoteForm;
import pl.warstwa.shop.print.QuoteNotFoundException;
import pl.warstwa.shop.print.QuoteRejectedException;
import pl.warstwa.shop.print.QuoteTexts;

import java.io.IOException;
import java.util.Locale;
import java.util.Map;

/** Druk z pliku klienta: wycena modelu STL, zmiana opcji, zamówienie i śledzenie zlecenia. */
@Controller
public class PrintController {

    private final PrintClient client;
    private final PrintQuotes quotes;
    private final MessageSource messages;
    private final QuoteTexts texts;
    private final PaymentClient payments;

    public PrintController(PrintClient client, PrintQuotes quotes, MessageSource messages, QuoteTexts texts,
                           PaymentClient payments) {
        this.client = client;
        this.quotes = quotes;
        this.messages = messages;
        this.texts = texts;
        this.payments = payments;
    }

    @GetMapping("/{lang:pl|en}/print")
    public String start(Model model) {
        if (!model.containsAttribute("quoteForm")) {
            model.addAttribute("quoteForm", new QuoteForm());
        }
        model.addAttribute("options", client.options());
        return "print";
    }

    @PostMapping("/{lang:pl|en}/print")
    public String upload(@PathVariable String lang, @RequestParam("file") MultipartFile file,
                         @Valid @ModelAttribute("quoteForm") QuoteForm form, BindingResult errors,
                         Locale locale, Model model) throws IOException {
        String problem = file.isEmpty() ? "print.error.noFile"
                : !hasModelName(file.getOriginalFilename()) ? "print.error.notModel"
                : errors.hasErrors() ? "print.error.options" : null;
        if (problem != null) {
            return startWith(messages.getMessage(problem, null, locale), model);
        }
        try {
            QuoteView quote = client.createQuote(file.getOriginalFilename(), file.getBytes(), form.toOptions());
            quotes.remember(quote.id(), quote.token());
            return "redirect:/" + lang + "/print/" + quote.id();
        } catch (QuoteRejectedException e) {
            return startWith(messages.getMessage("print.rejected", new Object[]{e.getMessage()}, locale), model);
        }
    }

    @GetMapping("/{lang:pl|en}/print/{id:\\d{1,18}}")
    public String quote(@PathVariable String lang, @PathVariable long id, Model model, RedirectAttributes redirect,
                        Locale locale) {
        try {
            QuoteView quote = client.quote(id, token(id));
            if (!model.containsAttribute("orderForm")) {
                model.addAttribute("orderForm", new PrintOrderForm());
            }
            return showQuote(quote, QuoteForm.of(quote), model);
        } catch (QuoteNotFoundException e) {
            return expired(lang, redirect, locale);
        }
    }

    @PostMapping("/{lang:pl|en}/print/{id:\\d{1,18}}/requote")
    public String requote(@PathVariable String lang, @PathVariable long id,
                          @Valid @ModelAttribute("quoteForm") QuoteForm form, BindingResult errors,
                          RedirectAttributes redirect, Locale locale) {
        try {
            if (errors.hasErrors()) {
                redirect.addFlashAttribute("problem", messages.getMessage("print.error.options", null, locale));
            } else {
                client.requote(id, token(id), form.toOptions());
            }
        } catch (QuoteRejectedException e) {
            redirect.addFlashAttribute("problem", messages.getMessage("print.rejected", new Object[]{e.getMessage()}, locale));
        } catch (QuoteNotFoundException e) {
            return expired(lang, redirect, locale);
        }
        return "redirect:/" + lang + "/print/" + id;
    }

    /**
     * Podgląd płyty z projektu Bambu Studio. Tylko dla przeglądarki, która wgrała plik (klucz szkicu jest
     * w jej sesji); obrazek przygotował serwer Warstwa, więc nie jest to oryginalny plik klienta.
     */
    @GetMapping(path = "/{lang:pl|en}/print/{id:\\d{1,18}}/plates/{plate:\\d{1,2}}.png", produces = MediaType.IMAGE_PNG_VALUE)
    @ResponseBody
    public ResponseEntity<byte[]> plateThumbnail(@PathVariable long id, @PathVariable int plate) {
        try {
            byte[] png = client.plateThumbnail(id, token(id), plate);
            return ResponseEntity.ok()
                    .contentType(MediaType.IMAGE_PNG)
                    .header("X-Content-Type-Options", "nosniff")
                    .header("Cache-Control", "private, max-age=3600")
                    .body(png);
        } catch (QuoteNotFoundException | QuoteRejectedException e) {
            return ResponseEntity.notFound().build();
        }
    }

    /** Ta sama zmiana opcji, ale dla skryptu strony: odpowiedź JSON zamiast przeładowania. */
    @PostMapping(path = "/{lang:pl|en}/print/{id:\\d{1,18}}/requote", produces = MediaType.APPLICATION_JSON_VALUE)
    @ResponseBody
    public ResponseEntity<Object> requoteLive(@PathVariable long id, @Valid @ModelAttribute("quoteForm") QuoteForm form,
                                              BindingResult errors, Locale locale) {
        if (errors.hasErrors()) {
            return problem(HttpStatus.UNPROCESSABLE_ENTITY, messages.getMessage("print.error.options", null, locale));
        }
        try {
            return ResponseEntity.ok(texts.live(client.requote(id, token(id), form.toOptions()), locale));
        } catch (QuoteRejectedException e) {
            return problem(HttpStatus.UNPROCESSABLE_ENTITY,
                    messages.getMessage("print.rejected", new Object[]{e.getMessage()}, locale));
        } catch (QuoteNotFoundException e) {
            return problem(HttpStatus.NOT_FOUND, messages.getMessage("print.expired", null, locale));
        }
    }

    private static ResponseEntity<Object> problem(HttpStatus status, String message) {
        return ResponseEntity.status(status).body(Map.of("problem", message));
    }

    @PostMapping("/{lang:pl|en}/print/{id:\\d{1,18}}/order")
    public String order(@PathVariable String lang, @PathVariable long id,
                        @Valid @ModelAttribute("orderForm") PrintOrderForm form, BindingResult errors,
                        Model model, RedirectAttributes redirect, Locale locale) {
        try {
            String token = token(id);
            if (errors.hasErrors()) {
                QuoteView quote = client.quote(id, token);
                return showQuote(quote, QuoteForm.of(quote), model);
            }
            OrderedPrint ordered = client.order(id, token, form.toRequest(CheckoutService.language(locale)));
            quotes.forget(id);
            redirect.addFlashAttribute("ordered", ordered);
            return "redirect:/" + lang + "/print/thanks";
        } catch (QuoteRejectedException e) {
            QuoteView quote = client.quote(id, token(id));
            model.addAttribute("problem", messages.getMessage("print.rejected", new Object[]{e.getMessage()}, locale));
            return showQuote(quote, QuoteForm.of(quote), model);
        } catch (QuoteNotFoundException e) {
            return expired(lang, redirect, locale);
        }
    }

    @GetMapping("/{lang:pl|en}/print/thanks")
    public String thanks(@PathVariable String lang, Model model) {
        return model.containsAttribute("ordered") ? "print-thanks" : "redirect:/" + lang + "/print";
    }

    @GetMapping("/{lang:pl|en}/track")
    public String trackForm() {
        return "track";
    }

    /** POST, żeby kod zlecenia nie trafiał do adresu strony, historii przeglądarki ani logów. */
    @PostMapping("/{lang:pl|en}/track")
    public String track(@RequestParam(defaultValue = "") String number, @RequestParam(defaultValue = "") String code,
                        Model model, Locale locale) {
        model.addAttribute("number", number);
        if (number.isBlank() || code.isBlank() || number.length() > 20 || code.length() > 12) {
            model.addAttribute("problem", messages.getMessage("track.notFound", null, locale));
            return "track";
        }
        client.track(number, code).ifPresentOrElse(
                tracking -> {
                    model.addAttribute("tracking", tracking);
                    model.addAttribute("code", code);
                    model.addAttribute("steps", PrintModels.Tracking.STEPS);
                },
                () -> model.addAttribute("problem", messages.getMessage("track.notFound", null, locale)));
        return "track";
    }

    /** „Zapłać” na stronie śledzenia: numer i kod przychodzą z formularza, nie z adresu. */
    @PostMapping("/{lang:pl|en}/track/pay")
    public String payPrint(@PathVariable String lang, @RequestParam(defaultValue = "") String number,
                           @RequestParam(defaultValue = "") String code, Model model, Locale locale) {
        try {
            return "redirect:" + payments.payPrint(number.trim(), code.trim(), lang).redirectUrl();
        } catch (PaymentRejectedException | PaymentNotFoundException e) {
            model.addAttribute("number", number);
            model.addAttribute("problem", messages.getMessage("pay.rejected", new Object[]{e.getMessage()}, locale));
            return "track";
        }
    }

    private String startWith(String problem, Model model) {
        model.addAttribute("problem", problem);
        model.addAttribute("options", client.options());
        return "print";
    }

    private String showQuote(QuoteView quote, QuoteForm form, Model model) {
        model.addAttribute("quote", quote);
        model.addAttribute("quoteForm", form);
        model.addAttribute("options", client.options());
        model.addAttribute("shippingMethods", PrintModels.SHIPPING_METHODS);
        return "print-quote";
    }

    private String expired(String lang, RedirectAttributes redirect, Locale locale) {
        redirect.addFlashAttribute("problem", messages.getMessage("print.expired", null, locale));
        return "redirect:/" + lang + "/print";
    }

    private String token(long id) {
        return quotes.token(id).orElseThrow(QuoteNotFoundException::new);
    }

    /** STL albo 3MF. Nazwa to tylko pierwsze sito: o formacie i tak decyduje serwer po zawartości pliku. */
    static boolean hasModelName(String fileName) {
        String name = fileName == null ? "" : fileName.toLowerCase(Locale.ROOT);
        return name.endsWith(".stl") || name.endsWith(".3mf");
    }
}
