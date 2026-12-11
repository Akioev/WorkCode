package com.example.workcode;

import java.util.List;

/** Станция «Слушать музыку»: колонка из нескольких треков. */
final class HomeStation {

    final List<Track> tracks;

    HomeStation(List<Track> tracks) {
        this.tracks = tracks;
    }
}
