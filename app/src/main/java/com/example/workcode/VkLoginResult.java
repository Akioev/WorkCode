package com.example.workcode;

/** Результат входа VK приходит в форму в главном потоке. */
final class VkLoginResult implements VkAuthCallback {

    private final VkLoginForm form;

    VkLoginResult(VkLoginForm form) {
        this.form = form;
    }

    @Override
    public void onResult(VkAuthResult result) {
        form.onAuthResult(result);
    }
}
