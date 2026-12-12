package pl.warstwa.api.web.common;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import pl.warstwa.api.domain.common.InvalidOperationException;
import pl.warstwa.api.domain.common.NotFoundException;

import static org.hamcrest.Matchers.is;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class ApiExceptionHandlerTest {

    private final MockMvc mvc = MockMvcBuilders.standaloneSetup(new ThrowingController())
            .setControllerAdvice(new ApiExceptionHandler())
            .build();

    @Test
    void missingRecordIsReportedAsNotFound() throws Exception {
        mvc.perform(get("/missing"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail", is("Filament o id 5 nie istnieje")));
    }

    @Test
    void brokenBusinessRuleIsReportedAsConflict() throws Exception {
        mvc.perform(get("/rule"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail", is("Rekord jest już w koszu")));
    }

    @Test
    void invalidBodyListsOffendingFields() throws Exception {
        mvc.perform(post("/validated").contentType(APPLICATION_JSON).content("{\"name\":\"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.name").exists());
    }

    @Test
    void unreadableBodyGivesGenericMessageWithoutInternals() throws Exception {
        mvc.perform(post("/validated").contentType(APPLICATION_JSON).content("{nie json"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail", is("Nieprawidłowy format danych")));
    }

    @RestController
    static class ThrowingController {

        @GetMapping("/missing")
        void missing() {
            throw new NotFoundException("Filament", 5L);
        }

        @GetMapping("/rule")
        void rule() {
            throw new InvalidOperationException("Rekord jest już w koszu");
        }

        @PostMapping("/validated")
        void validated(@Valid @RequestBody Payload payload) {
        }

        record Payload(@NotBlank String name) {
        }
    }
}
