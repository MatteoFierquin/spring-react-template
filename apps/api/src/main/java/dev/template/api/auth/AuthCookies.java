package dev.template.api.auth;

import dev.template.api.common.config.AuthProperties;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.time.Duration;
import java.time.Instant;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Component;

/** Web refresh token: httpOnly, Secure, SameSite=Strict, scoped to /api/v1/auth. */
@Component
public class AuthCookies {

    private final AuthProperties.Cookie config;

    public AuthCookies(AuthProperties props) {
        this.config = props.refreshCookie();
    }

    public void write(HttpServletResponse response, String refreshToken, Instant expiresAt) {
        Duration maxAge = Duration.between(Instant.now(), expiresAt);
        response.addHeader(
                HttpHeaders.SET_COOKIE,
                base(refreshToken).maxAge(maxAge).build().toString());
    }

    public void clear(HttpServletResponse response) {
        response.addHeader(HttpHeaders.SET_COOKIE, base("").maxAge(0).build().toString());
    }

    public String read(HttpServletRequest request) {
        if (request.getCookies() == null) return null;
        for (Cookie cookie : request.getCookies()) {
            if (config.name().equals(cookie.getName())) return cookie.getValue();
        }
        return null;
    }

    private ResponseCookie.ResponseCookieBuilder base(String value) {
        return ResponseCookie.from(config.name(), value)
                .httpOnly(true)
                .secure(config.secure())
                .sameSite("Strict")
                .path(config.path());
    }
}
