package com.example.workcode;

/** Ответ на запрос SMS-кода: обновляет подсказку в форме входа. */
final class VkSmsResult implements VkSmsCallback {

    private final VkLoginForm form;

    VkSmsResult(VkLoginForm form) {
        this.form = form;
    }

    @Override
    public void onResult(boolean sent, String message) {
        form.onSmsResult(sent, message);
    }
}
