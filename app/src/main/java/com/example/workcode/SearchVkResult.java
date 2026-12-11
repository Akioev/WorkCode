package com.example.workcode;

import java.util.ArrayList;
import java.util.List;

/** Ответ поиска VK: применяется только для актуального поколения запроса. */
final class SearchVkResult implements VkCallback<List<Track>> {

    private final SearchFragment owner;
    private final int generation;

    SearchVkResult(SearchFragment owner, int generation) {
        this.owner = owner;
        this.generation = generation;
    }

    @Override
    public void onSuccess(List<Track> result) {
        owner.applyOnlineResult(generation, result);
    }

    @Override
    public void onError(String message) {
        // Ошибка VK не заслоняет локальные результаты: онлайн-часть пустая.
        owner.applyOnlineResult(generation, new ArrayList<>());
    }
}
