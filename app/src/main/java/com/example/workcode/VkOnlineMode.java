package com.example.workcode;

/** Режимы вкладки «Онлайн» для подключённого VK. */
final class VkOnlineMode {

    static final int MY_AUDIO = 0;
    static final int RECOMMENDATIONS = 1;
    static final int PLAYLISTS = 2;
    /** Поиск по каталогу VK: не чип, а результат строки поиска. */
    static final int SEARCH = 3;

    static final String[] LABELS = {"Мои аудио", "Рекомендации", "Плейлисты ВК"};

    private VkOnlineMode() {
    }
}
