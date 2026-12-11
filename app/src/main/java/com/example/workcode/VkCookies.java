package com.example.workcode;

import android.webkit.CookieManager;

/** Куки WebView для доменов VK: очищаются при отключении аккаунта. */
final class VkCookies {

    private static final String[] VK_HOSTS = {
            "https://vk.com", "https://api.vk.com", "https://oauth.vk.com",
            "https://m.vk.com", "https://login.vk.com"
    };

    private VkCookies() {
    }

    /** Удаляет куки только доменов VK, не трогая остальное хранилище WebView. */
    static void clear() {
        CookieManager manager = CookieManager.getInstance();
        for (String url : VK_HOSTS) {
            String cookie = manager.getCookie(url);
            if (cookie == null || cookie.isEmpty()) continue;
            for (String part : cookie.split(";")) {
                int eq = part.indexOf('=');
                String name = (eq > 0 ? part.substring(0, eq) : part).trim();
                if (name.isEmpty()) continue;
                manager.setCookie(url, name + "=; Max-Age=0; Path=/");
            }
        }
        manager.flush();
    }
}
