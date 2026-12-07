package dev.template.api.common.security;

import dev.template.api.common.config.AppProperties;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.util.Base64;
import javax.crypto.Cipher;
import javax.crypto.Mac;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.stereotype.Component;

/** AES-256-GCM. The app key protects secrets at rest; {@link #deriveKey} builds one-off keys. */
@Component
public class SecretCipher {

    private static final int IV_LENGTH = 12;
    private static final int TAG_BITS = 128;

    private final SecretKey appKey;

    public SecretCipher(AppProperties properties) {
        if (properties.encryptionKey() == null || properties.encryptionKey().isBlank()) {
            throw new IllegalStateException("app.encryption-key (APP_ENCRYPTION_KEY) is required");
        }
        byte[] key = Base64.getDecoder().decode(properties.encryptionKey());
        if (key.length != 32) {
            throw new IllegalStateException("app.encryption-key must be 32 bytes, base64-encoded");
        }
        this.appKey = new SecretKeySpec(key, "AES");
    }

    public String encrypt(String plaintext) {
        return Base64.getEncoder().encodeToString(encrypt(appKey, plaintext.getBytes(StandardCharsets.UTF_8)));
    }

    public String decrypt(String ciphertext) {
        return new String(decrypt(appKey, Base64.getDecoder().decode(ciphertext)), StandardCharsets.UTF_8);
    }

    /** HMAC-SHA256(secret, purpose) as an AES key: different from the stored SHA-256 hash of the secret. */
    public static SecretKey deriveKey(String secret, String purpose) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            return new SecretKeySpec(mac.doFinal(purpose.getBytes(StandardCharsets.UTF_8)), "AES");
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException(e);
        }
    }

    public static byte[] encrypt(SecretKey key, byte[] plaintext) {
        try {
            byte[] iv = Tokens.randomBytes(IV_LENGTH);
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.ENCRYPT_MODE, key, new GCMParameterSpec(TAG_BITS, iv));
            byte[] encrypted = cipher.doFinal(plaintext);
            return ByteBuffer.allocate(iv.length + encrypted.length)
                    .put(iv)
                    .put(encrypted)
                    .array();
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException(e);
        }
    }

    public static byte[] decrypt(SecretKey key, byte[] payload) {
        try {
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.DECRYPT_MODE, key, new GCMParameterSpec(TAG_BITS, payload, 0, IV_LENGTH));
            return cipher.doFinal(payload, IV_LENGTH, payload.length - IV_LENGTH);
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("Decryption failed", e);
        }
    }
}
