package com.example.workcode;

import android.net.Uri;

/** Достаёт access_token из чистой строки токена или ссылки blank.html#access_token=… */
final class VkTokenParser {

    private VkTokenParser() {
    }

    /** Токен или пустая строка, если распознать не удалось. */
    static String token(String raw) {
        if (raw == null) return "";
        String text = raw.trim();
        if (text.isEmpty()) return "";
        int marker = text.indexOf("access_token=");
        if (marker < 0) {
            // Чистый токен: без ссылок и параметров.
            return text.contains(" ") || text.contains("&") || text.contains("#") ? "" : text;
        }
        String rest = text.substring(marker + "access_token=".length());
        int end = rest.length();
        for (char stop : new char[]{'&', '#', ' '}) {
            int index = rest.indexOf(stop);
            if (index >= 0 && index < end) end = index;
        }
        return Uri.decode(rest.substring(0, end));
    }

    /** user_id из ссылки (или пустая строка). */
    static String userId(String raw) {
        if (raw == null) return "";
        String text = raw.trim();
        int marker = text.indexOf("user_id=");
        if (marker < 0) return "";
        String rest = text.substring(marker + "user_id=".length());
        int end = rest.length();
        for (char stop : new char[]{'&', '#', ' '}) {
            int index = rest.indexOf(stop);
            if (index >= 0 && index < end) end = index;
        }
        return rest.substring(0, end);
    }
}
