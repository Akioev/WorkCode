package com.example.workcode;

import java.util.ArrayList;
import java.util.List;

/** Ответ онлайн-поиска: применяется, только если запрос всё ещё актуален. */
final class SearchOnlineResult implements OnlineResult {

    private final SearchFragment owner;
    private final int generation;

    SearchOnlineResult(SearchFragment owner, int generation) {
        this.owner = owner;
        this.generation = generation;
    }

    @Override
    public void onResult(List<Track> tracks) {
        owner.applyOnlineResult(generation, tracks);
    }

    @Override
    public void onError(String message) {
        // Ошибка сети не должна заслонять локальные результаты: просто пустой онлайн.
        owner.applyOnlineResult(generation, new ArrayList<>());
    }
}
