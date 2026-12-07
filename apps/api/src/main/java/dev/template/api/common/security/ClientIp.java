package dev.template.api.common.security;

import jakarta.servlet.http.HttpServletRequest;

/**
 * Client IP. {@code server.forward-headers-strategy=framework} already rewrites the remote address
 * from X-Forwarded-For when the API sits behind the reverse proxy.
 */
public final class ClientIp {

    private ClientIp() {}

    public static String of(HttpServletRequest request) {
        return request.getRemoteAddr();
    }
}
