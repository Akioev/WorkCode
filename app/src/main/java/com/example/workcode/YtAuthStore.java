package com.example.workcode;

import android.content.Context;
import android.content.SharedPreferences;

import java.security.MessageDigest;

/**
 * Настройки YouTube Music: включён ли источник и сохранённые куки Google-аккаунта.
 * Куки нужны только для личной библиотеки (Часть 2), поиск и потоки работают без входа.
 */
final class YtAuthStore {

    private static final String FILE = "yt_session";
    private static final String KEY_ENABLED = "enabled";
    private static final String KEY_COOKIES = "cookie_header";
    private static final String KEY_SAPISID = "sapisid";
    private static final String KEY_ACCOUNT = "account_name";

    private final SharedPreferences sp;

    YtAuthStore(Context context) {
        sp = context.getSharedPreferences(FILE, Context.MODE_PRIVATE);
    }

    // --- активный источник ---

    /** Включён ли YouTube Music как онлайн-источник (по умолчанию нет). */
    boolean isEnabled() {
        return sp.getBoolean(KEY_ENABLED, false);
    }

    void setEnabled(boolean enabled) {
        sp.edit().putBoolean(KEY_ENABLED, enabled).apply();
    }

    // --- аккаунт Google ---

    boolean isSignedIn() {
        return !cookieHeader().isEmpty() && !sapisid().isEmpty();
    }

    String cookieHeader() {
        return sp.getString(KEY_COOKIES, "");
    }

    String sapisid() {
        return sp.getString(KEY_SAPISID, "");
    }

    String accountName() {
        return sp.getString(KEY_ACCOUNT, "");
    }

    void saveCookies(String cookieHeader, String sapisid, String accountName) {
        sp.edit()
                .putString(KEY_COOKIES, cookieHeader == null ? "" : cookieHeader)
                .putString(KEY_SAPISID, sapisid == null ? "" : sapisid)
                .putString(KEY_ACCOUNT, accountName == null ? "" : accountName)
                .apply();
    }

    void clearAccount() {
        sp.edit()
                .remove(KEY_COOKIES)
                .remove(KEY_SAPISID)
                .remove(KEY_ACCOUNT)
                .apply();
    }

    /**
     * Заголовок Authorization для запросов от имени аккаунта:
     * SAPISIDHASH &lt;ts&gt;_&lt;sha1(ts + " " + sapisid + " " + origin)&gt;.
     */
    String buildSapisidHash(String origin) {
        String sapisid = sapisid();
        if (sapisid.isEmpty()) return "";
        long timestamp = System.currentTimeMillis() / 1000L;
        String raw = timestamp + " " + sapisid + " " + origin;
        return "SAPISIDHASH " + timestamp + "_" + sha1Hex(raw);
    }

    private static String sha1Hex(String value) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-1");
            byte[] bytes = digest.digest(value.getBytes("UTF-8"));
            StringBuilder sb = new StringBuilder();
            for (byte b : bytes) sb.append(String.format("%02x", b));
            return sb.toString();
        } catch (Exception e) {
            return "";
        }
    }
}
