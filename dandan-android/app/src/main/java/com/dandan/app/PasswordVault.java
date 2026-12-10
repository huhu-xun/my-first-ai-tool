package com.dandan.app;

import android.content.Context;
import android.util.Base64;
import java.security.MessageDigest;
import java.security.SecureRandom;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

final class PasswordVault {
    private static final int ITERATIONS = 150000;
    private static final int KEY_BITS = 256;

    static void set(Context context, String password) throws Exception {
        byte[] salt = new byte[16];
        new SecureRandom().nextBytes(salt);
        byte[] hash = derive(password, salt);
        byte[] combined = new byte[salt.length + hash.length];
        System.arraycopy(salt, 0, combined, 0, salt.length);
        System.arraycopy(hash, 0, combined, salt.length, hash.length);
        SecureStore.put(context, "app_password_hash", Base64.encodeToString(combined, Base64.NO_WRAP));
    }

    static boolean hasPassword(Context context) {
        return !SecureStore.get(context, "app_password_hash", "").isEmpty();
    }

    static boolean verify(Context context, String password) {
        try {
            String encoded = SecureStore.get(context, "app_password_hash", "");
            if (encoded.isEmpty()) return false;
            byte[] combined = Base64.decode(encoded, Base64.NO_WRAP);
            if (combined.length != 48) return false;
            byte[] salt = new byte[16], expected = new byte[32];
            System.arraycopy(combined, 0, salt, 0, 16);
            System.arraycopy(combined, 16, expected, 0, 32);
            return MessageDigest.isEqual(expected, derive(password, salt));
        } catch (Exception e) { return false; }
    }

    private static byte[] derive(String password, byte[] salt) throws Exception {
        PBEKeySpec spec = new PBEKeySpec(password.toCharArray(), salt, ITERATIONS, KEY_BITS);
        try { return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded(); }
        finally { spec.clearPassword(); }
    }

    private PasswordVault() { }
}
