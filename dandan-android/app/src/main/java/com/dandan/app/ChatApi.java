package com.dandan.app;

import org.json.JSONObject;
import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

final class ChatApi {
    static final String BASE_URL = "https://dandan-ai.akayichun.workers.dev";

    interface Callback {
        void onSuccess(String reply);
        void onError(String message);
    }

    static void send(String accessCode, String message, String history, Callback callback) {
        send(accessCode, message, history, null, null, callback);
    }

    static void send(String accessCode, String message, String history, String imageBase64, String mimeType, Callback callback) {
        HttpURLConnection connection = null;
        try {
            URL url = new URL(BASE_URL + "/v1/chat");
            connection = (HttpURLConnection) url.openConnection();
            connection.setRequestMethod("POST");
            connection.setConnectTimeout(15000);
            connection.setReadTimeout(60000);
            connection.setDoOutput(true);
            connection.setRequestProperty("Content-Type", "application/json; charset=utf-8");
            connection.setRequestProperty("Authorization", "Bearer " + accessCode);
            JSONObject body = new JSONObject();
            body.put("message", message);
            body.put("history", history == null ? "" : history);
            if (imageBase64 != null && mimeType != null) {
                JSONObject image = new JSONObject();
                image.put("data", imageBase64);
                image.put("mimeType", mimeType);
                body.put("image", image);
            }
            byte[] bytes = body.toString().getBytes(StandardCharsets.UTF_8);
            try (OutputStream out = connection.getOutputStream()) { out.write(bytes); }
            int status = connection.getResponseCode();
            InputStream stream = status >= 200 && status < 300
                    ? connection.getInputStream() : connection.getErrorStream();
            StringBuilder text = new StringBuilder();
            if (stream != null) {
                try (BufferedReader reader = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8))) {
                    String line;
                    while ((line = reader.readLine()) != null) text.append(line);
                }
            }
            JSONObject result = new JSONObject(text.toString());
            if (status >= 200 && status < 300) {
                String reply = result.optString("reply", "");
                if (reply.isEmpty()) callback.onError("蛋蛋暂时没有返回文字，请稍后重试。");
                else callback.onSuccess(reply);
            } else {
                callback.onError(result.optString("error", "请求失败（HTTP " + status + "）。"));
            }
        } catch (java.net.SocketTimeoutException e) {
            callback.onError("连接超时，请检查网络后重试。");
        } catch (Exception e) {
            callback.onError("暂时无法连接蛋蛋服务，请稍后重试。");
        } finally {
            if (connection != null) connection.disconnect();
        }
    }

    private ChatApi() {}
}
