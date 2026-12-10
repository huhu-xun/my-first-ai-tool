package com.dandan.app;

import android.content.Context;
import org.json.JSONObject;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import javax.crypto.Cipher;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.PBEKeySpec;
import javax.crypto.spec.SecretKeySpec;

final class BackupManager {
    private static final int ITERATIONS = 180000;

    static void exportBackup(Context context, OutputStream output, String password) throws Exception {
        JSONObject payload = new JSONObject();
        payload.put("version", 1);
        payload.put("createdAt", System.currentTimeMillis());
        payload.put("chat_sessions", SecureStore.get(context, "chat_sessions", "[]"));
        payload.put("memory_items", SecureStore.get(context, "memory_items", "[]"));
        payload.put("reminder_items", SecureStore.get(context, "reminder_items", "[]"));
        byte[] salt = new byte[16], iv = new byte[12];
        SecureRandom random = new SecureRandom(); random.nextBytes(salt); random.nextBytes(iv);
        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(Cipher.ENCRYPT_MODE, derive(password, salt), new GCMParameterSpec(128, iv));
        byte[] encrypted = cipher.doFinal(payload.toString().getBytes(StandardCharsets.UTF_8));
        output.write(salt); output.write(iv); output.write(encrypted); output.flush();
    }

    static void importBackup(Context context, InputStream input, String password) throws Exception {
        java.io.ByteArrayOutputStream buffer = new java.io.ByteArrayOutputStream();
        byte[] chunk = new byte[8192]; int count;
        while ((count = input.read(chunk)) != -1) {
            if (buffer.size() + count > 30 * 1024 * 1024) throw new IllegalArgumentException("备份文件过大。");
            buffer.write(chunk, 0, count);
        }
        byte[] all = buffer.toByteArray();
        if (all.length < 45) throw new IllegalArgumentException("备份文件大小无效。");
        byte[] salt = new byte[16], iv = new byte[12], encrypted = new byte[all.length - 28];
        System.arraycopy(all, 0, salt, 0, 16);
        System.arraycopy(all, 16, iv, 0, 12);
        System.arraycopy(all, 28, encrypted, 0, encrypted.length);
        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(Cipher.DECRYPT_MODE, derive(password, salt), new GCMParameterSpec(128, iv));
        JSONObject payload = new JSONObject(new String(cipher.doFinal(encrypted), StandardCharsets.UTF_8));
        if (payload.optInt("version", -1) != 1) throw new IllegalArgumentException("不支持的备份版本。");
        String sessions = payload.optString("chat_sessions", "[]");
        String memories = payload.optString("memory_items", "[]");
        String reminders = payload.optString("reminder_items", "[]");
        SecureStore.put(context, "chat_sessions", sessions);
        SecureStore.put(context, "memory_items", memories);
        SecureStore.put(context, "reminder_items", reminders);
    }

    private static SecretKeySpec derive(String password, byte[] salt) throws Exception {
        PBEKeySpec spec = new PBEKeySpec(password.toCharArray(), salt, ITERATIONS, 256);
        try {
            byte[] key = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();
            return new SecretKeySpec(key, "AES");
        } finally { spec.clearPassword(); }
    }

    private BackupManager() { }
}
