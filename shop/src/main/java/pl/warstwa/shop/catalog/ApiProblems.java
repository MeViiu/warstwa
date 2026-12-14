package pl.warstwa.shop.catalog;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.IOException;

/** Komunikat dla klienta z odpowiedzi błędu serwera Warstwa (format Problem Details). */
public final class ApiProblems {

    private ApiProblems() {
    }

    public static String detail(ObjectMapper objectMapper, byte[] body) {
        try {
            JsonNode problem = objectMapper.readTree(body);
            return problem.path("detail").asText("");
        } catch (IOException e) {
            return "";
        }
    }
}
