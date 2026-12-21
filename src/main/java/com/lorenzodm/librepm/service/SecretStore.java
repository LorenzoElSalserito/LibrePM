package com.lorenzodm.librepm.service;

import com.lorenzodm.librepm.api.exception.ConflictException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.util.Base64;

/**
 * Secrets at rest (webhook secrets, access tokens): AES-256-GCM under the installation key {@code LIBREPM_SECRET_KEY}
 * (32 bytes, Base64). The desktop app creates that key once, keeps it in the system keychain and hands it to the
 * backend when it starts; a server deployment sets it in its environment. Without a key no secret is stored, and the
 * features that need one say so.
 */
@Service
public class SecretStore {

    private static final String PREFIX = "v1:";
    private static final int IV_LENGTH = 12;
    private static final int TAG_BITS = 128;

    private final SecretKeySpec key;
    private final SecureRandom random = new SecureRandom();

    public SecretStore(@Value("${LIBREPM_SECRET_KEY:}") String encodedKey) {
        this.key = parse(encodedKey);
    }

    private static SecretKeySpec parse(String encodedKey) {
        if (encodedKey == null || encodedKey.isBlank()) return null;
        try {
            byte[] bytes = Base64.getDecoder().decode(encodedKey.trim());
            return bytes.length == 32 ? new SecretKeySpec(bytes, "AES") : null;
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    public boolean available() {
        return key != null;
    }

    /** The secret sealed for the database; 409 when this installation has no key. */
    public String seal(String secret) {
        requireKey();
        try {
            byte[] iv = new byte[IV_LENGTH];
            random.nextBytes(iv);
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.ENCRYPT_MODE, key, new GCMParameterSpec(TAG_BITS, iv));
            byte[] sealed = cipher.doFinal(secret.getBytes(StandardCharsets.UTF_8));
            return PREFIX + Base64.getEncoder().encodeToString(ByteBuffer.allocate(iv.length + sealed.length).put(iv).put(sealed).array());
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("Secret could not be sealed", e);
        }
    }

    /** The secret, or {@code null} when nothing is stored, the key is missing or another key sealed it. */
    public String open(String sealed) {
        if (sealed == null || key == null || !sealed.startsWith(PREFIX)) return null;
        try {
            byte[] bytes = Base64.getDecoder().decode(sealed.substring(PREFIX.length()));
            if (bytes.length <= IV_LENGTH) return null;
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.DECRYPT_MODE, key, new GCMParameterSpec(TAG_BITS, bytes, 0, IV_LENGTH));
            return new String(cipher.doFinal(bytes, IV_LENGTH, bytes.length - IV_LENGTH), StandardCharsets.UTF_8);
        } catch (GeneralSecurityException | IllegalArgumentException e) {
            return null;
        }
    }

    public void requireKey() {
        if (key == null) throw new ConflictException("SECRET_STORE_UNAVAILABLE");
    }
}
