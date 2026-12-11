package com.example.workcode;

/** Жанры обзора на экране «Поиск»: подпись, запрос, градиент и иконка. */
final class Genres {

    static final String[] NAMES = {
            "Поп", "Хип-хоп", "Рок", "Электроника", "Lo-Fi", "Джаз", "Инди", "Классика"
    };
    static final String[] QUERIES = {
            "pop", "hip hop", "rock", "electronic", "lofi", "jazz", "indie", "classical"
    };
    /** Двухцветный градиент TL_BR для каждой карточки: приглушённые тёмные оттенки. */
    static final int[][] GRADIENTS = {
            {0xFF3A2D18, 0xFF1B1916}, // Поп: тёплый янтарь
            {0xFF3A1F24, 0xFF1A1617}, // Хип-хоп: бордо
            {0xFF35231D, 0xFF191716}, // Рок: графит с медью
            {0xFF183136, 0xFF151A1C}, // Электроника: бирюза
            {0xFF25213A, 0xFF17161E}, // Lo-Fi: индиго
            {0xFF2F2C1B, 0xFF181815}, // Джаз: бронза
            {0xFF1B3025, 0xFF151A17}, // Инди: изумруд
            {0xFF311E30, 0xFF19161A}  // Классика: слива
    };
    /** Иконки жанров: нота, наушники, диск, волна, микрофон, звезда, эквалайзер, колонка. */
    static final int[] ICONS = {
            R.drawable.ic_genre_note,
            R.drawable.ic_genre_headphones,
            R.drawable.ic_genre_disc,
            R.drawable.ic_genre_wave,
            R.drawable.ic_genre_mic,
            R.drawable.ic_genre_star,
            R.drawable.ic_genre_equalizer,
            R.drawable.ic_genre_speaker
    };

    private Genres() {
    }

    static int count() {
        return NAMES.length;
    }

    static String name(int index) {
        return NAMES[index];
    }

    static String query(int index) {
        return QUERIES[index];
    }

    static int colorStart(int index) {
        return GRADIENTS[index][0];
    }

    static int colorEnd(int index) {
        return GRADIENTS[index][1];
    }

    static int icon(int index) {
        return ICONS[index];
    }
}
