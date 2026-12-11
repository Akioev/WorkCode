package com.example.workcode;

import android.content.Context;
import android.widget.Toast;

/**
 * Общие операции сессии VK для шторки «Сервисы»:
 * проверка токена, сохранение сессии и отключение аккаунта.
 */
final class VkSessionManager {

    private final Context context;
    private final VkAuthStore auth;
    private final VkMusicProvider provider;
    private final ServicesListener listener;
    private ServicesSheet sheet;

    VkSessionManager(Context context, ServicesListener listener) {
        this.context = context;
        this.auth = new VkAuthStore(context);
        this.provider = new VkMusicProvider(auth);
        this.listener = listener;
    }

    VkAuthStore auth() {
        return auth;
    }

    /** Шторка нужна, чтобы перерисовать карточку после ответа VK. */
    void setSheet(ServicesSheet sheet) {
        this.sheet = sheet;
    }

    boolean isConnected() {
        return auth.isConnected();
    }

    /** Проверяет токен через users.get и сохраняет сессию при успехе. */
    void connect(String token, String knownUserId) {
        String clean = VkTokenParser.token(token);
        if (clean.isEmpty()) {
            show("Не удалось распознать токен");
            return;
        }
        provider.fetchProfile(clean, new VkProfileCallback(this, clean,
                knownUserId == null ? "" : knownUserId));
    }

    /** Профиль получен: сохраняем сессию и сообщаем экранам. */
    void onProfile(VkProfile profile, String token, String knownUserId) {
        if (profile == null) {
            show("VK не вернул профиль");
            return;
        }
        String userId = profile.userId.isEmpty() ? knownUserId : profile.userId;
        auth.saveSession(token, userId, profile.name, profile.avatarUrl);
        show("VK Музыка подключена");
        if (sheet != null) sheet.refreshCard();
        if (listener != null) listener.onVkSessionChanged();
    }

    void onProfileError(String message) {
        show(message == null || message.isEmpty() ? "Не удалось войти в VK" : message);
    }

    /** Отключает аккаунт: сессия и куки WebView. */
    void disconnect() {
        auth.clearSession();
        VkCookies.clear();
        show("VK Музыка отключена");
        if (listener != null) listener.onVkSessionChanged();
    }

    private void show(String text) {
        Toast.makeText(context, text, Toast.LENGTH_SHORT).show();
    }
}
