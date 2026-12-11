package com.example.workcode;

import androidx.activity.OnBackPressedCallback;

/** Кнопка «Назад» на экране плеера: сначала анимация ухода вниз, потом закрытие. */
final class PlayerBackCallback extends OnBackPressedCallback {

    interface OnBack {
        void onBack();
    }

    private final OnBack onBack;

    PlayerBackCallback(OnBack onBack) {
        super(true);
        this.onBack = onBack;
    }

    @Override
    public void handleOnBackPressed() {
        setEnabled(false);
        onBack.onBack();
    }
}
