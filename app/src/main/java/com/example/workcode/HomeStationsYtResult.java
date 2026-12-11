package com.example.workcode;

import java.util.List;

/** Чарты YouTube Music для станций «Главной»: при ошибке остаётся обычная подборка. */
final class HomeStationsYtResult implements YtTrackCallback {

    private final LibraryFragment owner;

    HomeStationsYtResult(LibraryFragment owner) {
        this.owner = owner;
    }

    @Override
    public void onTracks(List<Track> tracks) {
        if (tracks == null || tracks.isEmpty()) {
            owner.fallbackOnlineStations();
            return;
        }
        owner.onOnlineStations(tracks);
    }

    @Override
    public void onError(String message) {
        owner.fallbackOnlineStations();
    }
}
