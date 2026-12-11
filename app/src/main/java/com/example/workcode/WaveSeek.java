package com.example.workcode;

/** Перемотка по волне: доля позиции 0..1. Отдельный файл: без вложенных классов. */
interface WaveSeek {
    void onSeek(float fraction);
}
