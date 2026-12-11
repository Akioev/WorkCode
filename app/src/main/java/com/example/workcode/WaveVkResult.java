package com.example.workcode;

import java.util.List;

/** Рекомендации VK для «Моей волны»: на ошибке поток продолжается обычной подборкой. */
final class WaveVkResult implements VkCallback<List<Track>> {

    private final WaveEngine engine;

    WaveVkResult(WaveEngine engine) {
        this.engine = engine;
    }

    @Override
    public void onSuccess(List<Track> result) {
        engine.onResult(result);
    }

    @Override
    public void onError(String message) {
        engine.loadOnlineFallback();
    }
}
