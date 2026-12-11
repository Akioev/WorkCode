package com.example.workcode;

import java.util.Objects;

/** Один аудиотрек: локальный (content:// URI) или онлайн (http(s)-ссылка). */
public final class Track {

    public final long id;
    public final String title;
    public final String artist;
    public final String album;
    public final long durationMs;
    /** Источник воспроизведения: content:// URI для локальных, URL для онлайн. */
    public final String data;
    /** URL обложки (для онлайн-треков) или пустая строка. */
    public final String cover;

    public Track(long id, String title, String artist, String album, long durationMs, String data) {
        this(id, title, artist, album, durationMs, data, "");
    }

    public Track(long id, String title, String artist, String album, long durationMs,
                 String data, String cover) {
        this.id = id;
        this.title = title == null ? "Без названия" : title;
        this.artist = artist == null ? "Неизвестный исполнитель" : artist;
        this.album = album == null ? "" : album;
        this.durationMs = durationMs;
        this.data = data == null ? "" : data;
        this.cover = cover == null ? "" : cover;
    }

    /** Длительность в формате м:сс (или «--:--», если неизвестна). */
    public String durationText() {
        if (durationMs <= 0L) return "--:--";
        long total = durationMs / 1000L;
        return String.format("%d:%02d", total / 60, total % 60);
    }

    /** Строка для поиска по названию, исполнителю и альбому. */
    public String searchable() {
        return (title + " " + artist + " " + album).toLowerCase();
    }

    /** Уникальный ключ трека: источник (URI/URL) важнее числового id. */
    private String identity() {
        return data.isEmpty() ? ("id:" + id) : data;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Track)) return false;
        Track other = (Track) o;
        return identity().equals(other.identity());
    }

    @Override
    public int hashCode() {
        return Objects.hash(identity());
    }
}
