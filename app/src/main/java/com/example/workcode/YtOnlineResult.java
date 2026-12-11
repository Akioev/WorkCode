package com.example.workcode;

import java.util.List;

/** Треки YouTube Music для вкладки «Онлайн»: добавляет страницу к списку. */
final class YtOnlineResult implements YtTrackCallback {

    private final OnlineFragment owner;
    private final int mode;

    YtOnlineResult(OnlineFragment owner, int mode) {
        this.owner = owner;
        this.mode = mode;
    }

    @Override
    public void onTracks(List<Track> tracks) {
        owner.onYtTracks(mode, tracks);
    }

    @Override
    public void onError(String message) {
        owner.onYtError(mode, message);
    }
}
