package dev.template.api.auth;

import dev.template.api.common.security.ClientIp;
import jakarta.servlet.http.HttpServletRequest;

/** Who is calling: IP (rate limiting), user agent (default device name), web mode. */
public record ClientInfo(String ip, String userAgent, boolean webHeader) {

    public static final String CLIENT_HEADER = "X-Client";

    public static ClientInfo of(HttpServletRequest request) {
        return new ClientInfo(
                ClientIp.of(request),
                request.getHeader("User-Agent"),
                "web".equalsIgnoreCase(request.getHeader(CLIENT_HEADER)));
    }

    public String deviceName(String requested) {
        String name = requested != null && !requested.isBlank() ? requested : userAgent;
        if (name == null) return null;
        return name.length() > 255 ? name.substring(0, 255) : name;
    }
}
