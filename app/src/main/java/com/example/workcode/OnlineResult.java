package com.example.workcode;

import java.util.List;

/** Результат запроса к онлайн-каталогу. Отдельный файл: без вложенных классов. */
interface OnlineResult {
    void onResult(List<Track> tracks);

    void onError(String message);
}
