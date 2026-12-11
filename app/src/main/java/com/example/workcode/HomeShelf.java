package com.example.workcode;

import java.util.List;

/** Карточка полки «Миксы для вас» / «Недавние». */
final class HomeShelf {

    final String title;
    final String subtitle;
    final String overlay;
    final List<Track> tracks;
    final Track art;

    HomeShelf(String title, String subtitle, String overlay, List<Track> tracks, Track art) {
        this.title = title;
        this.subtitle = subtitle;
        this.overlay = overlay;
        this.tracks = tracks;
        this.art = art;
    }
}
