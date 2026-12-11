package com.example.workcode;

import android.content.Context;
import android.content.SharedPreferences;

/** Сессия VK Музыки: токен, пользователь и User-Agent для запросов. */
final class VkAuthStore {

    /** UA, под которым VK отдаёт аудио сторонним клиентам. */
    static final String DEFAULT_USER_AGENT =
            "KateMobileAndroid/56 lite-460 (Android 4.4.2; SDK 19; x86; "
                    + "unknown Android SDK built for x86; en)";

    private static final String FILE = "vk_session";
    private static final String KEY_TOKEN = "access_token";
    private static final String KEY_USER_ID = "user_id";
    private static final String KEY_USER_NAME = "user_name";
    private static final String KEY_AVATAR = "user_avatar";
    private static final String KEY_USER_AGENT = "user_agent";

    private final SharedPreferences sp;

    VkAuthStore(Context context) {
        sp = context.getSharedPreferences(FILE, Context.MODE_PRIVATE);
    }

    boolean isConnected() {
        String token = accessToken();
        return token != null && !token.isEmpty();
    }

    void saveSession(String token, String userId, String userName, String avatarUrl) {
        if (token == null) return;
        sp.edit()
                .putString(KEY_TOKEN, token.trim())
                .putString(KEY_USER_ID, userId == null ? "" : userId)
                .putString(KEY_USER_NAME, userName == null ? "" : userName)
                .putString(KEY_AVATAR, avatarUrl == null ? "" : avatarUrl)
                .apply();
    }

    /** UA, под которым получен токен: VK сверяет его при запросах к аудио. */
    void saveUserAgent(String userAgent) {
        if (userAgent == null || userAgent.isEmpty()) return;
        sp.edit().putString(KEY_USER_AGENT, userAgent).apply();
    }

    void clearSession() {
        // UA остаётся: он не является частью сессии.
        sp.edit()
                .remove(KEY_TOKEN)
                .remove(KEY_USER_ID)
                .remove(KEY_USER_NAME)
                .remove(KEY_AVATAR)
                .apply();
    }

    String accessToken() {
        return sp.getString(KEY_TOKEN, "");
    }

    String userId() {
        return sp.getString(KEY_USER_ID, "");
    }

    String userName() {
        return sp.getString(KEY_USER_NAME, "");
    }

    String userAvatarUrl() {
        return sp.getString(KEY_AVATAR, "");
    }

    String userAgent() {
        String ua = sp.getString(KEY_USER_AGENT, "");
        return ua == null || ua.isEmpty() ? DEFAULT_USER_AGENT : ua;
    }
}
