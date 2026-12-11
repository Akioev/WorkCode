package com.example.workcode;

import java.util.List;

/** Одна группа (альбом или исполнитель) для списка. Отдельный файл: без вложенных классов. */
final class GroupItem {

    final String title;
    final String subtitle;
    final List<Track> tracks;

    GroupItem(String title, String subtitle, List<Track> tracks) {
        this.title = title;
        this.subtitle = subtitle;
        this.tracks = tracks;
    }
}
