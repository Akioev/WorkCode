package com.example.workcode;

/** Ответ на запрос SMS-кода при 2FA: текст для пользователя. */
interface VkSmsCallback {
    void onResult(boolean sent, String message);
}
