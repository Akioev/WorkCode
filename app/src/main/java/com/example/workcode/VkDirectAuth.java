package com.example.workcode;

import android.os.Handler;
import android.os.Looper;

import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

/**
 * Прямой вход в VK через oauth.vk.com/token (как в сторонних клиентах):
 * POST в фоновом потоке, результат в главном. Поддерживает 2FA и капчу.
 */
final class VkDirectAuth {

    private static final String TOKEN_URL = "https://oauth.vk.com/token";
    private static final String API = "https://api.vk.com/method/";
    private static final String VERSION = "5.131";

    private final Handler main = new Handler(Looper.getMainLooper());

    /**
     * Вход по логину и паролю. Повторный вызов с теми же данными плюс код 2FA
     * или капча завершает проверку.
     */
    void signIn(VkClientProfile profile, String username, String password,
                String code, String captchaSid, String captchaKey,
                VkAuthCallback callback) {
        String body = "grant_type=password"
                + "&client_id=" + encode(profile.clientId())
                + "&client_secret=" + encode(profile.clientSecret())
                + "&username=" + encode(username)
                + "&password=" + encode(password)
                + "&scope=" + encode("audio,offline")
                + "&2fa_supported=1"
                + "&v=" + VERSION;
        if (notEmpty(code)) body += "&code=" + encode(code);
        if (notEmpty(captchaSid) && notEmpty(captchaKey)) {
            body += "&captcha_sid=" + encode(captchaSid)
                    + "&captcha_key=" + encode(captchaKey);
        }
        post(TOKEN_URL, body, profile.userAgent(), callback);
    }

    /** Запрос кода по SMS для текущей сессии 2FA. */
    void requestSmsCode(String validationSid, String userAgent, VkSmsCallback callback) {
        new Thread(() -> {
            String message;
            boolean sent;
            try {
                String url = API + "auth.validatePhone?sid=" + encode(validationSid)
                        + "&v=" + VERSION;
                HttpURLConnection conn = (HttpURLConnection) new URL(url).openConnection();
                conn.setConnectTimeout(10000);
                conn.setReadTimeout(15000);
                conn.setRequestProperty("User-Agent", userAgent);
                JSONObject root = new JSONObject(read(conn));
                JSONObject error = root.optJSONObject("error");
                if (error != null) {
                    sent = false;
                    message = "VK #" + error.optInt("error_code", 0) + ": "
                            + error.optString("error_msg", "не удалось отправить код");
                } else {
                    sent = true;
                    message = "Код отправлен по SMS";
                }
                conn.disconnect();
            } catch (Exception e) {
                sent = false;
                message = "Нет связи с VK";
            }
            final boolean ok = sent;
            final String text = message;
            main.post(() -> callback.onResult(ok, text));
        }, "vk-sms").start();
    }

    /** Понимает ли HTTP-статус тело ошибки: VK отвечает 401 на 2FA, капчу и неверный пароль. */
    private void post(String urlText, String body, String userAgent, VkAuthCallback callback) {
        new Thread(() -> {
            VkAuthResult result;
            try {
                HttpURLConnection conn = (HttpURLConnection) new URL(urlText).openConnection();
                conn.setConnectTimeout(10000);
                conn.setReadTimeout(20000);
                conn.setRequestMethod("POST");
                conn.setDoOutput(true);
                conn.setRequestProperty("Content-Type",
                        "application/x-www-form-urlencoded");
                conn.setRequestProperty("User-Agent", userAgent);
                byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
                conn.setFixedLengthStreamingMode(bytes.length);
                try (OutputStream out = conn.getOutputStream()) {
                    out.write(bytes);
                }
                // Критично: при статусе >= 400 тело лежит в errorStream, а не в inputStream.
                result = parse(new JSONObject(read(conn)), userAgent);
                conn.disconnect();
            } catch (Exception e) {
                result = VkAuthResult.error("Нет связи с VK");
            }
            final VkAuthResult done = result;
            main.post(() -> callback.onResult(done));
        }, "vk-auth").start();
    }

    /** Читает тело успешного ответа или ответа об ошибке. */
    private static String read(HttpURLConnection conn) throws Exception {
        int status = conn.getResponseCode();
        InputStream in = status >= 400 ? conn.getErrorStream() : conn.getInputStream();
        if (in == null) return "";
        try (InputStream stream = in) {
            ByteArrayOutputStream buffer = new ByteArrayOutputStream();
            byte[] chunk = new byte[4096];
            int read;
            while ((read = stream.read(chunk)) != -1) buffer.write(chunk, 0, read);
            return buffer.toString(StandardCharsets.UTF_8.name());
        }
    }

    /** JSON ответа: токен, 2FA, капча или ошибка. */
    static VkAuthResult parse(JSONObject root, String userAgent) {
        String token = root.optString("access_token", "");
        String userId = root.optString("user_id", "");
        if (!token.isEmpty()) return VkAuthResult.success(token, userId, userAgent);

        String error = root.optString("error", "");
        String description = root.optString("error_description", "");
        if ("need_validation".equals(error)) {
            return VkAuthResult.twoFactor(userAgent,
                    root.optString("validation_type", ""),
                    root.optString("validation_sid", ""),
                    root.optString("phone_mask", ""),
                    root.optString("redirect_uri", ""));
        }
        if ("need_captcha".equals(error)) {
            return VkAuthResult.captcha(userAgent,
                    root.optString("captcha_sid", ""),
                    root.optString("captcha_img", ""));
        }
        if (error.isEmpty()) {
            return VkAuthResult.error(description.isEmpty()
                    ? "VK вернул пустой ответ" : description);
        }
        if ("invalid_client".equals(error)) {
            return VkAuthResult.error("Клиент VK отклонён: " + description);
        }
        if ("invalid_grant".equals(error)) {
            return VkAuthResult.error("Неверный логин или пароль");
        }
        return VkAuthResult.error(description.isEmpty() ? error : description);
    }

    private static boolean notEmpty(String value) {
        return value != null && !value.isEmpty();
    }

    private static String encode(String value) {
        try {
            return URLEncoder.encode(value == null ? "" : value, "UTF-8");
        } catch (Exception e) {
            return "";
        }
    }
}
