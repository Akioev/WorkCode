package com.example.workcode;

import java.util.List;

/** Радио YouTube Music для «Моей волны»: на ошибке продолжает прежней подборкой. */
final class WaveYtResult implements YtTrackCallback {

    private final WaveEngine engine;

    WaveYtResult(WaveEngine engine) {
        this.engine = engine;
    }

    @Override
    public void onTracks(List<Track> tracks) {
        engine.onResult(tracks);
    }

    @Override
    public void onError(String message) {
        engine.onYtRadioEmpty();
    }
}
