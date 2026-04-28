package com.pigeongate.security;

import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.HexFormat;

/**
 * Generates opaque API keys and the matching SHA-256 digests we store. Raw keys
 * are returned only once to the user; everything we keep on disk is the digest
 * plus a short prefix and last4 used for UX.
 */
@Component
public class ApiKeyHasher {

    public static final String PREFIX = "pgnf_";
    private static final int RANDOM_BYTES = 24;

    private final SecureRandom random = new SecureRandom();

    public GeneratedKey generate() {
        byte[] bytes = new byte[RANDOM_BYTES];
        random.nextBytes(bytes);
        String body = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        String raw = PREFIX + body;
        String last4 = raw.substring(raw.length() - 4);
        return new GeneratedKey(raw, hash(raw), PREFIX, last4);
    }

    public String hash(String rawKey) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(rawKey.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 unavailable", e);
        }
    }

    public record GeneratedKey(String raw, String hash, String prefix, String last4) {
    }
}
