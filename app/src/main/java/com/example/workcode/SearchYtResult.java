package com.example.workcode;

import java.util.ArrayList;
import java.util.List;

/** Поиск YouTube Music: результат применяется только для актуального поколения. */
final class SearchYtResult implements YtTrackCallback {

    private final SearchFragment owner;
    private final int generation;

    SearchYtResult(SearchFragment owner, int generation) {
        this.owner = owner;
        this.generation = generation;
    }

    @Override
    public void onTracks(List<Track> tracks) {
        owner.applyOnlineResult(generation, tracks);
    }

    @Override
    public void onError(String message) {
        // Ошибка YT не заслоняет локальные результаты: онлайн-часть пустая.
        owner.applyOnlineResult(generation, new ArrayList<>());
    }
}
