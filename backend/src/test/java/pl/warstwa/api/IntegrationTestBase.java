package pl.warstwa.api;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.transaction.annotation.Transactional;
import pl.warstwa.api.domain.employee.Role;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;

/**
 * Wspólna baza testów integracyjnych: pełny kontekst Springa, baza H2, MockMvc.
 * Każdy test działa w transakcji wycofywanej po zakończeniu, więc testy się nie widzą nawzajem.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
public abstract class IntegrationTestBase {

    @Autowired
    protected MockMvc mvc;

    @Autowired
    protected ObjectMapper objectMapper;

    protected static RequestPostProcessor as(Role role) {
        return jwt().jwt(token -> token.subject(role.name().toLowerCase()))
                .authorities(new SimpleGrantedAuthority("ROLE_" + role.name()));
    }

    protected ResultActions getAs(Role role, String url) throws Exception {
        return mvc.perform(get(url).with(as(role)));
    }

    protected ResultActions postAs(Role role, String url, Object body) throws Exception {
        return mvc.perform(withJson(post(url), body).with(as(role)));
    }

    protected ResultActions putAs(Role role, String url, Object body) throws Exception {
        return mvc.perform(withJson(put(url), body).with(as(role)));
    }

    protected ResultActions patchAs(Role role, String url, Object body) throws Exception {
        return mvc.perform(withJson(patch(url), body).with(as(role)));
    }

    protected ResultActions deleteAs(Role role, String url) throws Exception {
        return mvc.perform(delete(url).with(as(role)));
    }

    protected long idFrom(ResultActions result) throws Exception {
        return json(result).get("id").asLong();
    }

    protected JsonNode json(ResultActions result) throws Exception {
        return objectMapper.readTree(result.andReturn().getResponse().getContentAsString());
    }

    protected MockHttpServletRequestBuilder withJson(MockHttpServletRequestBuilder request, Object body) throws Exception {
        String content = body instanceof String text ? text : objectMapper.writeValueAsString(body);
        return request.contentType(MediaType.APPLICATION_JSON).content(content);
    }
}
