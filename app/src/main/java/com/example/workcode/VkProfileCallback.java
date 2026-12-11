package com.example.workcode;

/** Ответ users.get: сессия сохраняется после проверки токена. */
final class VkProfileCallback implements VkCallback<VkProfile> {

    private final VkSessionManager manager;
    private final String token;
    private final String knownUserId;

    VkProfileCallback(VkSessionManager manager, String token, String knownUserId) {
        this.manager = manager;
        this.token = token;
        this.knownUserId = knownUserId;
    }

    @Override
    public void onSuccess(VkProfile result) {
        manager.onProfile(result, token, knownUserId);
    }

    @Override
    public void onError(String message) {
        manager.onProfileError(message);
    }
}
