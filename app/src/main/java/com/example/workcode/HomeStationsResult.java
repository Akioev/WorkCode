package com.example.workcode;

import java.util.List;

/** Онлайн-подборка для станций «Главной»: обновляет колонки после ответа. */
final class HomeStationsResult implements OnlineResult {

    private final LibraryFragment owner;

    HomeStationsResult(LibraryFragment owner) {
        this.owner = owner;
    }

    @Override
    public void onResult(List<Track> tracks) {
        owner.onOnlineStations(tracks);
    }

    @Override
    public void onError(String message) {
        // Нет сети: остаются локальные и закэшированные треки.
    }
}
