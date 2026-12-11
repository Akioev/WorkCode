package com.example.workcode;

import android.content.Intent;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;

import com.google.android.material.button.MaterialButton;

/**
 * Карточка YouTube Music в шторке «Сервисы»: включение источника без логина
 * и необязательный вход в Google для личных лайков.
 */
final class ServicesYtCard {

    private final ServicesSheet sheet;
    private final YtAuthStore store;
    private final ServicesListener listener;

    private final TextView status;
    private final MaterialButton toggle;
    private final TextView signIn;

    private final ActivityResultLauncher<Intent> launcher;

    ServicesYtCard(ServicesSheet sheet, View root, ServicesListener listener,
                   ActivityResultLauncher<Intent> launcher) {
        this.sheet = sheet;
        this.store = new YtAuthStore(sheet.requireContext());
        this.listener = listener;
        this.launcher = launcher;

        status = root.findViewById(R.id.ytStatus);
        toggle = root.findViewById(R.id.ytToggle);
        signIn = root.findViewById(R.id.ytSignIn);

        toggle.setOnClickListener(v -> toggleEnabled());
        signIn.setOnClickListener(v -> onSignInClick());
        render();
    }

    private void toggleEnabled() {
        boolean enabled = !store.isEnabled();
        store.setEnabled(enabled);
        Toast.makeText(sheet.requireContext(),
                enabled ? "YouTube Music включён" : "YouTube Music выключен",
                Toast.LENGTH_SHORT).show();
        render();
        if (listener != null) listener.onVkSessionChanged();
    }

    private void onSignInClick() {
        if (store.isSignedIn()) {
            store.clearAccount();
            render();
            if (listener != null) listener.onVkSessionChanged();
            return;
        }
        if (launcher != null) launcher.launch(new Intent(sheet.requireContext(),
                YtAuthActivity.class));
    }

    /** Вход в Google завершён: обновляем карточку и экраны. */
    void onAuthResult() {
        render();
        if (listener != null) listener.onVkSessionChanged();
    }

    void render() {
        boolean enabled = store.isEnabled();
        boolean signedIn = store.isSignedIn();
        status.setText(!enabled ? "Выключен"
                : signedIn ? "Активен • Google аккаунт" : "Активен");
        status.setTextColor(sheet.getResources().getColor(
                enabled ? R.color.accent : R.color.text_dim, null));
        toggle.setText(enabled ? "Отключить" : "Включить");
        signIn.setText(signedIn ? "Выйти из Google" : "Войти в Google (мои лайки)");
    }
}
