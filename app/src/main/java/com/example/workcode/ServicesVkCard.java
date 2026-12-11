package com.example.workcode;

import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapShader;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Shader;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;

import com.google.android.material.button.MaterialButton;

/** Карточка VK Музыки внутри шторки «Сервисы»: вход, ручной токен, отключение. */
final class ServicesVkCard {

    private final ServicesSheet sheet;
    private final VkSessionManager session;

    private final TextView userName;
    private final TextView status;
    private final TextView manualToggle;
    private final View manualBlock;
    private final EditText tokenInput;
    private final MaterialButton login;
    private final TextView disconnect;
    private final TextView monogram;
    private final ImageView avatar;
    /** Аватарка, которую сейчас показываем: защита от устаревшей загрузки. */
    private String avatarShown = "";

    private final ActivityResultLauncher<Intent> launcher;
    private boolean manualOpen;

    ServicesVkCard(ServicesSheet sheet, VkSessionManager session, View root,
                   ActivityResultLauncher<Intent> launcher) {
        this.sheet = sheet;
        this.session = session;
        this.launcher = launcher;

        userName = root.findViewById(R.id.vkUserName);
        status = root.findViewById(R.id.vkStatus);
        manualToggle = root.findViewById(R.id.vkManualToggle);
        manualBlock = root.findViewById(R.id.vkManualBlock);
        tokenInput = root.findViewById(R.id.vkTokenInput);
        login = root.findViewById(R.id.vkLogin);
        disconnect = root.findViewById(R.id.vkDisconnect);
        monogram = root.findViewById(R.id.vkMonogram);
        avatar = root.findViewById(R.id.vkAvatar);

        login.setOnClickListener(v -> openOAuth());
        manualToggle.setOnClickListener(v -> toggleManual());
        root.findViewById(R.id.vkManualConnect).setOnClickListener(v -> connectManual());
        disconnect.setOnClickListener(v -> {
            session.disconnect();
            render();
        });

        render();
    }

    private void openOAuth() {
        if (launcher == null) return;
        launcher.launch(new Intent(sheet.requireContext(), VkOAuthActivity.class));
    }

    /** Результат VkOAuthActivity: токен, user_id и User-Agent, под которым он получен. */
    void onOAuthResult(Intent data) {
        if (data == null) return;
        String token = data.getStringExtra(VkLoginForm.EXTRA_TOKEN);
        String userId = data.getStringExtra(VkLoginForm.EXTRA_USER_ID);
        String userAgent = data.getStringExtra(VkLoginForm.EXTRA_USER_AGENT);
        if (token != null && !token.isEmpty()) {
            if (userAgent != null && !userAgent.isEmpty()) {
                session.auth().saveUserAgent(userAgent);
            }
            session.connect(token, userId);
        }
    }

    private void toggleManual() {
        manualOpen = !manualOpen;
        manualBlock.setVisibility(manualOpen ? View.VISIBLE : View.GONE);
        manualToggle.setText(manualOpen ? "Скрыть ввод токена" : "Ввести токен вручную");
    }

    private void connectManual() {
        String raw = tokenInput.getText() == null ? "" : tokenInput.getText().toString();
        if (VkTokenParser.token(raw).isEmpty()) {
            tokenInput.setError("Вставьте токен или ссылку с access_token");
            return;
        }
        session.connect(raw, VkTokenParser.userId(raw));
    }

    /** Перерисовывает карточку под текущее состояние сессии. */
    void render() {
        boolean connected = session.isConnected();
        VkAuthStore auth = session.auth();
        userName.setText(connected
                ? (auth.userName().isEmpty() ? "VK Музыка" : auth.userName())
                : "Не подключено");
        status.setVisibility(connected ? View.VISIBLE : View.GONE);
        status.setText(connected ? "Подключено" : "");
        login.setVisibility(connected ? View.GONE : View.VISIBLE);
        manualToggle.setVisibility(connected ? View.GONE : View.VISIBLE);
        manualBlock.setVisibility(connected || !manualOpen ? View.GONE : View.VISIBLE);
        disconnect.setVisibility(connected ? View.VISIBLE : View.GONE);

        String avatarUrl = auth.userAvatarUrl();
        boolean showAvatar = connected && !avatarUrl.isEmpty();
        monogram.setVisibility(showAvatar ? View.GONE : View.VISIBLE);
        if (showAvatar) {
            if (!avatarUrl.equals(avatarShown)) {
                avatarShown = avatarUrl;
                avatar.setVisibility(View.GONE);
                AlbumArt.loadUrlAsync(avatarUrl, this::setAvatar);
            }
        } else {
            avatarShown = "";
            avatar.setImageDrawable(null);
            avatar.setVisibility(View.GONE);
        }
    }

    /** Аватарка пришла: обрезаем в круг и показываем поверх монограммы. */
    private void setAvatar(Bitmap bitmap) {
        if (bitmap == null || avatar == null) return;
        avatar.setImageBitmap(circle(bitmap));
        avatar.setVisibility(View.VISIBLE);
        monogram.setVisibility(View.GONE);
    }

    /** Квадратная обрезка картинки по кругу. */
    private Bitmap circle(Bitmap src) {
        int size = Math.min(src.getWidth(), src.getHeight());
        Bitmap out = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(out);
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        paint.setShader(new BitmapShader(src, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP));
        canvas.drawCircle(size / 2f, size / 2f, size / 2f, paint);
        return out;
    }
}
