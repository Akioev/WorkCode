package com.example.workcode;

import java.util.List;

/** Рекомендации VK для станций «Главной»: при ошибке остаётся обычная онлайн-подборка. */
final class HomeStationsVkResult implements VkCallback<List<Track>> {

    private final LibraryFragment owner;

    HomeStationsVkResult(LibraryFragment owner) {
        this.owner = owner;
    }

    @Override
    public void onSuccess(List<Track> result) {
        if (result == null || result.isEmpty()) {
            owner.fallbackOnlineStations();
            return;
        }
        owner.onOnlineStations(result);
    }

    @Override
    public void onError(String message) {
        owner.fallbackOnlineStations();
    }
}
