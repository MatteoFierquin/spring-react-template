package dev.template.api.auth;

import dev.template.api.auth.AuthDtos.RecoveryCodesResponse;
import dev.template.api.auth.AuthDtos.TwoFactorSetupResponse;
import dev.template.api.common.config.AppProperties;
import dev.template.api.common.error.ApiException;
import dev.template.api.common.security.SecretCipher;
import dev.template.api.common.security.Tokens;
import dev.template.api.user.User;
import dev.template.api.user.UserRepository;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.OptionalLong;
import java.util.UUID;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** TOTP 2FA: enable (pending secret) → confirm (activates, returns recovery codes) → disable. */
@Service
public class TwoFactorService {

    private static final int RECOVERY_CODES = 8;
    private static final String ALPHABET = "abcdefghjkmnpqrstuvwxyz23456789";
    private static final SecureRandom RANDOM = new SecureRandom();

    private final UserRepository users;
    private final RecoveryCodeRepository recoveryCodes;
    private final SecretCipher cipher;
    private final PasswordEncoder passwordEncoder;
    private final AppProperties app;
    private final Clock clock;

    public TwoFactorService(
            UserRepository users,
            RecoveryCodeRepository recoveryCodes,
            SecretCipher cipher,
            PasswordEncoder passwordEncoder,
            AppProperties app,
            Clock clock) {
        this.users = users;
        this.recoveryCodes = recoveryCodes;
        this.cipher = cipher;
        this.passwordEncoder = passwordEncoder;
        this.app = app;
        this.clock = clock;
    }

    @Transactional
    public TwoFactorSetupResponse enable(UUID userId) {
        User user = users.findById(userId).orElseThrow();
        if (user.isTwoFactorEnabled()) throw ApiException.conflict(AuthErrors.TWO_FACTOR_ALREADY_ENABLED);
        String secret = Totp.newSecret();
        user.setTotpSecret(cipher.encrypt(secret));
        user.setTotpLastUsedStep(null);
        return new TwoFactorSetupResponse(secret, Totp.otpauthUri(app.name(), user.getEmail(), secret));
    }

    @Transactional
    public RecoveryCodesResponse confirm(UUID userId, String code) {
        User user = users.findById(userId).orElseThrow();
        if (user.isTwoFactorEnabled()) throw ApiException.conflict(AuthErrors.TWO_FACTOR_ALREADY_ENABLED);
        if (user.getTotpSecret() == null) throw ApiException.badRequest(AuthErrors.TWO_FACTOR_NOT_PENDING);
        if (!verifyTotp(user, code)) throw ApiException.badRequest(AuthErrors.TWO_FACTOR_CODE_INVALID);
        user.setTotpEnabledAt(clock.instant());
        return new RecoveryCodesResponse(regenerateRecoveryCodes(user));
    }

    @Transactional
    public void disable(UUID userId, String password) {
        User user = users.findById(userId).orElseThrow();
        if (!passwordEncoder.matches(password, user.getPasswordHash())) {
            throw ApiException.badRequest(AuthErrors.INVALID_PASSWORD);
        }
        if (!user.isTwoFactorEnabled() && user.getTotpSecret() == null) {
            throw ApiException.badRequest(AuthErrors.TWO_FACTOR_NOT_ENABLED);
        }
        user.setTotpSecret(null);
        user.setTotpEnabledAt(null);
        user.setTotpLastUsedStep(null);
        recoveryCodes.deleteByUserId(user.getId());
    }

    /** Second login step: a TOTP code or an unused recovery code (consumed). */
    @Transactional
    public boolean verifyLogin(User user, String code, String recoveryCode) {
        if (code != null && !code.isBlank()) return verifyTotp(user, code.trim());
        if (recoveryCode == null || recoveryCode.isBlank()) return false;
        String hash = Tokens.sha256(normalize(recoveryCode));
        Instant now = clock.instant();
        return recoveryCodes.findUnusedByUserId(user.getId()).stream()
                .filter(c -> Tokens.constantTimeEquals(c.getCodeHash(), hash))
                .findFirst()
                .map(c -> {
                    c.markUsed(now);
                    return true;
                })
                .orElse(false);
    }

    private boolean verifyTotp(User user, String code) {
        String secret = cipher.decrypt(user.getTotpSecret());
        OptionalLong step = Totp.verify(secret, code, clock.instant(), user.getTotpLastUsedStep());
        step.ifPresent(user::setTotpLastUsedStep);
        return step.isPresent();
    }

    private List<String> regenerateRecoveryCodes(User user) {
        recoveryCodes.deleteByUserId(user.getId());
        Instant now = clock.instant();
        List<String> codes = new ArrayList<>();
        for (int i = 0; i < RECOVERY_CODES; i++) {
            String code = randomChars(5) + "-" + randomChars(5);
            codes.add(code);
            recoveryCodes.save(new RecoveryCode(user.getId(), Tokens.sha256(normalize(code)), now));
        }
        return codes;
    }

    private static String randomChars(int length) {
        StringBuilder sb = new StringBuilder(length);
        for (int i = 0; i < length; i++) sb.append(ALPHABET.charAt(RANDOM.nextInt(ALPHABET.length())));
        return sb.toString();
    }

    private static String normalize(String code) {
        return code.trim().toLowerCase(Locale.ROOT).replace("-", "").replace(" ", "");
    }
}
