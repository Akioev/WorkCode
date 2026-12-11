package com.example.workcode;

/** Режимы «Моей волны»: подпись под сферой и запрос к онлайн-каталогу. */
final class WaveMood {

    private static final String[] LABELS = {
            "Для вас", "Любимое", "Бодрое", "Спокойное",
            "Незнакомое", "Электроника", "Lo-Fi", "Рок"
    };
    private static final String[] ONLINE_QUERY = {
            "", "", "upbeat", "chill", "", "electronic", "lofi", "rock"
    };

    private WaveMood() {
    }

    static String[] labels() {
        return LABELS;
    }

    static String label(int index) {
        return LABELS[clamp(index)];
    }

    /** Запрос для OnlineProvider: пустая строка означает общую подборку. */
    static String onlineQuery(int index) {
        return ONLINE_QUERY[clamp(index)];
    }

    /** Описание режима для подписи под сферой. */
    static String description(int index) {
        switch (clamp(index)) {
            case 1:
                return "Только то, что вы лайкнули и собрали";
            case 2:
                return "Настроение: Бодрое";
            case 3:
                return "Настроение: Спокойное";
            case 4:
                return "Новые исполнители и редкие треки";
            case 5:
                return "Жанр: Электроника";
            case 6:
                return "Жанр: Lo-Fi";
            case 7:
                return "Жанр: Рок";
            default:
                return "Подстраивается под ваш вкус";
        }
    }

    /** Режимы, где стартуем сразу с онлайн-подборки. */
    static boolean onlineFirst(int index) {
        return clamp(index) == 4;
    }

    private static int clamp(int index) {
        return Math.max(0, Math.min(index, LABELS.length - 1));
    }
}
