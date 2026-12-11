package com.example.workcode;

import java.util.List;

/** Результат запроса к VK API: треки, плейлисты или профиль. */
interface VkCallback<T> {
    void onSuccess(T result);

    void onError(String message);

    /** Пустой результат для ошибки без данных. */
    static List<Track> emptyTracks() {
        return new java.util.ArrayList<>();
    }
}
