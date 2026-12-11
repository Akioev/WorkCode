package com.example.workcode;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.view.animation.AccelerateDecelerateInterpolator;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;

/** Простой сплеш: логотип и название, затем главный экран. */
public class SplashActivity extends AppCompatActivity {

    private static final long SPLASH_MS = 1200L;
    private final Handler handler = new Handler(Looper.getMainLooper());

    private final Runnable openMain = () -> {
        startActivity(new Intent(this, MainActivity.class));
        overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
        finish();
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        setTheme(R.style.Theme_Splash);
        super.onCreate(savedInstanceState);

        // Сплеш во весь экран: статус-бар остаётся (тёмный, светлые иконки), навигацию прячем.
        WindowCompat.setDecorFitsSystemWindows(getWindow(), false);
        WindowInsetsControllerCompat controller =
                WindowCompat.getInsetsController(getWindow(), getWindow().getDecorView());
        controller.setAppearanceLightStatusBars(false);
        controller.setAppearanceLightNavigationBars(false);
        controller.hide(WindowInsetsCompat.Type.navigationBars());

        setContentView(R.layout.activity_splash);

        View root = findViewById(R.id.splashRoot);
        root.setAlpha(0f);
        root.animate()
                .alpha(1f)
                .setDuration(450)
                .setInterpolator(new AccelerateDecelerateInterpolator())
                .start();

        handler.postDelayed(openMain, SPLASH_MS);
    }

    @Override
    protected void onDestroy() {
        handler.removeCallbacks(openMain);
        super.onDestroy();
    }
}
