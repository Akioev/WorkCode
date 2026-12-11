package com.example.workcode;

/** Ответ прямого входа в VK; вызывается в главном потоке. */
interface VkAuthCallback {
    void onResult(VkAuthResult result);
}
