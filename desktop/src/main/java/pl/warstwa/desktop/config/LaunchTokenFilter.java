package pl.warstwa.desktop.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

/**
 * W programie na komputer interfejs działa na losowym porcie tylko pod 127.0.0.1. Żeby inny program
 * albo inny użytkownik tego komputera nie mógł się do niego podłączyć, okno programu dostaje przy starcie
 * jednorazowo wylosowany klucz; serwer zamienia go na ciasteczko i bez niego odmawia każdego zapytania.
 */
public class LaunchTokenFilter extends OncePerRequestFilter {

    static final String COOKIE = "WARSTWA_OKNO";
    static final String PARAMETER = "launch";

    private final byte[] token;

    public LaunchTokenFilter(String token) {
        if (token == null || token.length() < 32) {
            throw new IllegalArgumentException("Klucz okna programu jest za krótki");
        }
        this.token = token.getBytes(StandardCharsets.UTF_8);
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        if (matches(cookie(request))) {
            chain.doFilter(request, response);
            return;
        }
        if (matches(request.getParameter(PARAMETER))) {
            response.addHeader("Set-Cookie", COOKIE + "=" + new String(token, StandardCharsets.UTF_8)
                    + "; Path=/; HttpOnly; SameSite=Strict");
            response.sendRedirect(request.getRequestURI());
            return;
        }
        response.sendError(HttpServletResponse.SC_FORBIDDEN, "Aplikację Warstwa otwiera się z menu Start, nie z przeglądarki");
    }

    private boolean matches(String provided) {
        return provided != null && MessageDigest.isEqual(token, provided.getBytes(StandardCharsets.UTF_8));
    }

    private static String cookie(HttpServletRequest request) {
        if (request.getCookies() == null) {
            return null;
        }
        for (Cookie cookie : request.getCookies()) {
            if (COOKIE.equals(cookie.getName())) {
                return cookie.getValue();
            }
        }
        return null;
    }
}
