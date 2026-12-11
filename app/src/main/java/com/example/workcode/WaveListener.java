package com.example.workcode;

/** Подписчик «Моей волны»: поток запущен или остановлен. */
interface WaveListener {
    /** Поток запущен или остановлен: обновить кнопку и пульсацию сферы. */
    void onWaveStateChanged(boolean active);
}
