package com.example.workcode;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/** Группирует плоский список треков по альбомам и исполнителям. */
final class TrackGroups {

    /** Альбом с его треками. Ключ — исполнитель + название альбома. */
    static final class Album {
        final String name;
        final String artist;
        final List<Track> tracks = new ArrayList<>();

        Album(String name, String artist) {
            this.name = name;
            this.artist = artist;
        }

        long durationMs() {
            long sum = 0;
            for (Track t : tracks) sum += t.durationMs;
            return sum;
        }
    }

    /** Исполнитель с числом его треков. */
    static final class Artist {
        final String name;
        final List<Track> tracks = new ArrayList<>();

        Artist(String name) {
            this.name = name;
        }
    }

    private TrackGroups() {
    }

    /** Альбомы по алфавиту; треки внутри альбома по номеру в списке. */
    static List<Album> albums(List<Track> tracks) {
        Map<String, Album> map = new TreeMap<>();
        if (tracks == null) return new ArrayList<>();
        for (Track t : tracks) {
            String albumName = t.album.isEmpty() ? "Без альбома" : t.album;
            String key = (t.artist + "\u0000" + albumName).toLowerCase();
            Album album = map.get(key);
            if (album == null) {
                album = new Album(albumName, t.artist);
                map.put(key, album);
            }
            album.tracks.add(t);
        }
        return new ArrayList<>(map.values());
    }

    /** Исполнители по алфавиту. */
    static List<Artist> artists(List<Track> tracks) {
        Map<String, Artist> map = new TreeMap<>();
        if (tracks == null) return new ArrayList<>();
        for (Track t : tracks) {
            String key = t.artist.toLowerCase();
            Artist artist = map.get(key);
            if (artist == null) {
                artist = new Artist(t.artist);
                map.put(key, artist);
            }
            artist.tracks.add(t);
        }
        return new ArrayList<>(map.values());
    }

    /** Треки одного исполнителя по альбомам, в исходном порядке. */
    static Map<String, List<Track>> byAlbumForArtist(List<Track> tracks) {
        Map<String, List<Track>> out = new LinkedHashMap<>();
        if (tracks == null) return out;
        for (Track t : tracks) {
            String album = t.album.isEmpty() ? "Без альбома" : t.album;
            List<Track> list = out.get(album);
            if (list == null) {
                list = new ArrayList<>();
                out.put(album, list);
            }
            list.add(t);
        }
        return out;
    }
}
