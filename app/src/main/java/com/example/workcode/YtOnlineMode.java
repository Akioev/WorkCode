package com.example.workcode;

/** Режимы вкладки «Онлайн» для активного YouTube Music. */
final class YtOnlineMode {

    static final int LIKED = 0;
    static final int CHARTS = 1;
    static final int SEARCH = 2;

    /** Чипы жанров: подпись и запрос к поиску YT. */
    static final String[] GENRE_LABELS = {
            "Поп", "Хип-хоп", "Рок", "Электроника", "Lo-Fi"
    };
    static final String[] GENRE_QUERIES = {
            "поп музыка", "хип хоп", "рок музыка", "электронная музыка", "lo-fi музыка"
    };

    private YtOnlineMode() {
    }
}
