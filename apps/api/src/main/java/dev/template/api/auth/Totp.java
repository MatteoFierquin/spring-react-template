package dev.template.api.auth;

import com.eatthepath.otp.TimeBasedOneTimePasswordGenerator;
import dev.template.api.common.security.Tokens;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.security.InvalidKeyException;
import java.time.Duration;
import java.time.Instant;
import java.util.OptionalLong;
import javax.crypto.spec.SecretKeySpec;
import org.apache.commons.codec.binary.Base32;

/** RFC 6238 TOTP (SHA-1, 6 digits, 30 s): what every authenticator app supports. */
public final class Totp {

    private static final Duration STEP = Duration.ofSeconds(30);
    private static final TimeBasedOneTimePasswordGenerator GENERATOR = new TimeBasedOneTimePasswordGenerator(STEP);
    private static final Base32 BASE32 = new Base32();

    private Totp() {}

    public static String newSecret() {
        return BASE32.encodeToString(Tokens.randomBytes(20)).replace("=", "");
    }

    public static String otpauthUri(String issuer, String account, String secret) {
        String label = enc(issuer) + ":" + enc(account);
        return "otpauth://totp/" + label + "?secret=" + secret + "&issuer=" + enc(issuer)
                + "&algorithm=SHA1&digits=6&period=30";
    }

    public static String code(String secret, Instant at) {
        try {
            SecretKeySpec key = new SecretKeySpec(BASE32.decode(secret), GENERATOR.getAlgorithm());
            return String.format("%06d", GENERATOR.generateOneTimePassword(key, at));
        } catch (InvalidKeyException e) {
            throw new IllegalStateException(e);
        }
    }

    /**
     * Checks the code against the previous, current and next steps.
     *
     * @return the matching time step, to be stored so the same code cannot be replayed
     */
    public static OptionalLong verify(String secret, String code, Instant now, Long lastUsedStep) {
        if (code == null || !code.matches("\\d{6}")) return OptionalLong.empty();
        long current = now.getEpochSecond() / STEP.getSeconds();
        for (long step = current - 1; step <= current + 1; step++) {
            if (lastUsedStep != null && step <= lastUsedStep) continue;
            String expected = code(secret, Instant.ofEpochSecond(step * STEP.getSeconds()));
            if (Tokens.constantTimeEquals(expected, code)) return OptionalLong.of(step);
        }
        return OptionalLong.empty();
    }

    private static String enc(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8).replace("+", "%20");
    }
}
