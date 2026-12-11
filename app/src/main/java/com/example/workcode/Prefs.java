package com.example.workcode;

import android.content.Context;
import android.content.SharedPreferences;

/** Небольшое хранилище настроек приложения (SharedPreferences). */
final class Prefs {

    private static final String FILE = "wave_player";
    private static final String KEY_LOADING_HINT = "loading_hint";

    private final SharedPreferences sp;

    Prefs(Context context) {
        sp = context.getSharedPreferences(FILE, Context.MODE_PRIVATE);
    }

    /** Сколько раз уже показывали подсказку «Загрузка…» (показываем только первые 2). */
    int loadingHintShown() {
        return sp.getInt(KEY_LOADING_HINT, 0);
    }

    void incrementLoadingHint() {
        sp.edit().putInt(KEY_LOADING_HINT, loadingHintShown() + 1).apply();
    }
}
