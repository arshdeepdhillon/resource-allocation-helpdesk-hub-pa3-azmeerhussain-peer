/*
 * ==============================================================================
 * Tool: GitHub Copilot CLI / Auto
 * Prompt Summary: AES-256-GCM encryption with an environment-provided key.
 * AI Contribution: 100% AI / 0% human
 * Human Modifications: None
 * Verification: Database ciphertext and plaintext reveal tests
 * Confidence: High
 * ==============================================================================
 */
package edu.bu.cs763.helpdesk.security;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.util.Base64;
import javax.crypto.Cipher;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class FieldEncryption {
    private static final SecureRandom RANDOM = new SecureRandom();
    private final SecretKey key;

    public FieldEncryption(@Value("${security.field-encryption.key}") String configuredKey) {
        if (configuredKey == null || configuredKey.isBlank()) {
            throw new IllegalStateException("FIELD_ENCRYPTION_KEY must be configured");
        }
        byte[] decoded;
        try {
            decoded = Base64.getDecoder().decode(configuredKey);
        } catch (IllegalArgumentException e) {
            throw new IllegalStateException("FIELD_ENCRYPTION_KEY must be Base64-encoded", e);
        }
        if (decoded.length != 32) {
            throw new IllegalStateException("FIELD_ENCRYPTION_KEY must decode to 32 bytes");
        }
        this.key = new SecretKeySpec(decoded, "AES");
    }

    public String encrypt(String plaintext) {
        if (plaintext == null) return null;
        try {
            byte[] nonce = new byte[12];
            RANDOM.nextBytes(nonce);
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.ENCRYPT_MODE, key, new GCMParameterSpec(128, nonce));
            byte[] ciphertext = cipher.doFinal(plaintext.getBytes(StandardCharsets.UTF_8));
            ByteBuffer output = ByteBuffer.allocate(nonce.length + ciphertext.length);
            output.put(nonce);
            output.put(ciphertext);
            return "v1:" + Base64.getEncoder().encodeToString(output.array());
        } catch (Exception e) {
            throw new IllegalStateException("Sensitive field encryption failed", e);
        }
    }

    public String decrypt(String stored) {
        if (stored == null) return null;
        if (!stored.startsWith("v1:")) {
            return stored; // Compatibility with pre-PA3 seed data.
        }
        try {
            byte[] raw = Base64.getDecoder().decode(stored.substring(3));
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.DECRYPT_MODE, key, new GCMParameterSpec(128, raw, 0, 12));
            byte[] plaintext = cipher.doFinal(raw, 12, raw.length - 12);
            return new String(plaintext, StandardCharsets.UTF_8);
        } catch (Exception e) {
            throw new IllegalStateException("Sensitive field decryption failed", e);
        }
    }
}
