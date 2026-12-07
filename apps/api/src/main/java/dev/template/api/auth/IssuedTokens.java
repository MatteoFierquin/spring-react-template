package dev.template.api.auth;

import java.time.Instant;
import java.util.UUID;

/** A freshly issued pair, in clear: only ever returned to the client, never stored. */
public record IssuedTokens(
        UUID sessionId,
        Platform platform,
        String accessToken,
        Instant accessTokenExpiresAt,
        String refreshToken,
        Instant refreshTokenExpiresAt) {

    private static final String SEP = "\n";

    String serialize() {
        return String.join(
                SEP,
                sessionId.toString(),
                platform.name(),
                accessToken,
                accessTokenExpiresAt.toString(),
                refreshToken,
                refreshTokenExpiresAt.toString());
    }

    static IssuedTokens deserialize(String value) {
        String[] p = value.split(SEP);
        return new IssuedTokens(
                UUID.fromString(p[0]), Platform.valueOf(p[1]), p[2], Instant.parse(p[3]), p[4], Instant.parse(p[5]));
    }
}
