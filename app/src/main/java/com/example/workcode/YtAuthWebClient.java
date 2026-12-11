package com.example.workcode;

import android.app.Activity;
import android.graphics.Bitmap;
import android.net.Uri;
import android.webkit.CookieManager;
import android.webkit.WebResourceRequest;
import android.webkit.WebView;
import android.webkit.WebViewClient;

/**
 * Ждёт появления SAPISID в куках YouTube Music и возвращает их в Activity.
 * Проверка идёт на каждом переходе страницы и при завершении её загрузки.
 */
final class YtAuthWebClient extends WebViewClient {

    static final String EXTRA_ACCOUNT = "yt_account";

    private static final String ORIGIN = "https://music.youtube.com";

    private final Activity activity;
    private final WebView web;
    private boolean finished;

    YtAuthWebClient(Activity activity, WebView web) {
        this.activity = activity;
        this.web = web;
    }

    @Override
    public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
        checkCookies();
        return super.shouldOverrideUrlLoading(view, request);
    }

    @Override
    public void onPageStarted(WebView view, String url, Bitmap favicon) {
        super.onPageStarted(view, url, favicon);
        checkCookies();
    }

    @Override
    public void onPageFinished(WebView view, String url) {
        super.onPageFinished(view, url);
        checkCookies();
    }

    /** Куки YouTube Music: как только есть SAPISID, сохраняем и закрываем экран. */
    private void checkCookies() {
        if (finished) return;
        CookieManager manager = CookieManager.getInstance();
        String cookie = manager.getCookie(ORIGIN);
        if (cookie == null || cookie.isEmpty()) return;

        String sapisid = cookieValue(cookie, "__Secure-3PAPISID");
        if (sapisid.isEmpty()) sapisid = cookieValue(cookie, "SAPISID");
        if (sapisid.isEmpty()) return;

        String account = cookieValue(cookie, "SID").isEmpty()
                ? "Google аккаунт" : "Google аккаунт";
        new YtAuthStore(activity).saveCookies(cookie, sapisid, account);
        finished = true;
        activity.setResult(Activity.RESULT_OK);
        activity.finish();
    }

    /** Значение куки по имени. */
    static String cookieValue(String cookieHeader, String name) {
        if (cookieHeader == null || name == null) return "";
        for (String part : cookieHeader.split(";")) {
            String trimmed = part.trim();
            int eq = trimmed.indexOf('=');
            if (eq <= 0) continue;
            if (trimmed.substring(0, eq).equals(name)) {
                return trimmed.substring(eq + 1);
            }
        }
        return "";
    }
}
