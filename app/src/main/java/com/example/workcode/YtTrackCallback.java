package com.example.workcode;

import java.util.List;

/** Результат запроса треков YouTube Music; вызывается в главном потоке. */
interface YtTrackCallback {
    void onTracks(List<Track> tracks);

    void onError(String message);
}
