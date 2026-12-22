package model.service;

import java.security.SecureRandom;
import java.util.Base64;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

/** Creates and checks the salted password hashes used by account Controllers. */
public final class PasswordHasher {
    private PasswordHasher() { }

    public static String createSalt() {
        byte[] salt = new byte[16];
        new SecureRandom().nextBytes(salt);
        return Base64.getEncoder().encodeToString(salt);
    }

    public static String hash(String password, String salt) {
        PBEKeySpec spec = null;
        try {
            byte[] saltBytes = Base64.getDecoder().decode(salt);
            spec = new PBEKeySpec(password.toCharArray(), saltBytes, 65536, 256);
            byte[] hash = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
                    .generateSecret(spec).getEncoded();
            return Base64.getEncoder().encodeToString(hash);
        } catch (Exception e) {
            throw new IllegalStateException("Password hashing is not available", e);
        } finally {
            if (spec != null) spec.clearPassword();
        }
    }

    public static boolean matches(String enteredPassword, String salt, String savedHash) {
        try {
            byte[] enteredHash = Base64.getDecoder().decode(hash(enteredPassword, salt));
            byte[] expectedHash = Base64.getDecoder().decode(savedHash);
            return java.security.MessageDigest.isEqual(enteredHash, expectedHash);
        } catch (IllegalArgumentException e) {
            return false;
        }
    }
}
