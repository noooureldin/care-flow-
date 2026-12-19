package com.careflow.service;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;

/** Stores passwords as salted PBKDF2 hashes, never as readable text. */
public final class PasswordHasher {

    private static final int ITERATIONS = 20_000;
    private static final int KEY_BITS = 256;
    private final SecureRandom random = new SecureRandom();

    public String newSalt() {
        byte[] salt = new byte[16];
        random.nextBytes(salt);
        return Base64.getEncoder().encodeToString(salt);
    }

    public String hash(String password, String salt) {
        try {
            PBEKeySpec spec = new PBEKeySpec(password.toCharArray(), Base64.getDecoder().decode(salt), ITERATIONS, KEY_BITS);
            byte[] key = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();
            return Base64.getEncoder().encodeToString(key);
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("Password hashing is not available on this Java installation", e);
        }
    }

    /** A damaged stored salt or hash can never match; it is not an error the user should see as a crash. */
    public boolean matches(String password, String salt, String expectedHash) {
        try {
            return MessageDigest.isEqual(hash(password, salt).getBytes(), expectedHash.getBytes());
        } catch (IllegalArgumentException damagedSalt) {
            return false;
        }
    }
}
