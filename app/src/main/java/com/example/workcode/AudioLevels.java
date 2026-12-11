package com.example.workcode;

/**
 * Общий канал между сервисом воспроизведения (там живёт анализатор)
 * и волной в плеере. Сейчас в UI волна не используется, поэтому данные
 * ничего не публикуют, а класс оставлен как точка расширения.
 */
final class AudioLevels {

    private static volatile float[] levels;
    private static volatile boolean available;

    private AudioLevels() {
    }

    static void publish(float[] data) {
        levels = data;
    }

    /** Последние уровни или null, если данных ещё нет. */
    static float[] latest() {
        return levels;
    }

    static void setAvailable(boolean value) {
        available = value;
        if (!value) levels = null;
    }

    /** Доступен ли реальный захват аудио на этом устройстве. */
    static boolean available() {
        return available;
    }
}
