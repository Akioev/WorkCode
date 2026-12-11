package com.example.workcode;

import android.annotation.SuppressLint;
import android.os.Bundle;
import android.webkit.CookieManager;
import android.webkit.WebSettings;
import android.webkit.WebView;

import androidx.appcompat.app.AppCompatActivity;

/**
 * Необязательный вход в Google для личных лайков YouTube Music.
 * Тёмная шапка приложения и WebView с обычным мобильным Chrome.
 */
public class YtAuthActivity extends AppCompatActivity {

    /** UA обычного мобильного Chrome: без "; wv", иначе Google блокирует вход. */
    static final String CHROME_UA =
            "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 "
                    + "(KHTML, like Gecko) Chrome/134.0.0.0 Mobile Safari/537.36";

    private WebView web;

    @SuppressLint("SetJavaScriptEnabled")
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_yt_auth);
        findViewById(R.id.ytBack).setOnClickListener(v -> finish());

        web = findViewById(R.id.ytWeb);
        WebSettings settings = web.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setUserAgentString(CHROME_UA);
        CookieManager.getInstance().setAcceptCookie(true);
        CookieManager.getInstance().setAcceptThirdPartyCookies(web, true);
        web.setWebViewClient(new YtAuthWebClient(this, web));
        web.loadUrl("https://music.youtube.com");
    }

    @Override
    public void onBackPressed() {
        // Назад внутри WebView, если есть история, иначе закрываем экран.
        if (web != null && web.canGoBack()) web.goBack();
        else super.onBackPressed();
    }

    @Override
    protected void onDestroy() {
        if (web != null) {
            web.setWebViewClient(null);
            web.destroy();
            web = null;
        }
        super.onDestroy();
    }
}
