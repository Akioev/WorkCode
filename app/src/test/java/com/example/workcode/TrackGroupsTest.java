package com.example.workcode;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** Группировка треков по альбомам и исполнителям. */
public class TrackGroupsTest {

    private Track track(long id, String artist, String album, String title) {
        return new Track(id, title, artist, album, 1000, "/x/" + id + ".mp3");
    }

    private final List<Track> data = Arrays.asList(
            track(1, "Alpha", "First", "a1"),
            track(2, "Alpha", "First", "a2"),
            track(3, "Alpha", "Second", "a3"),
            track(4, "Beta", "Third", "b1"));

    @Test
    public void albumsGroupedByNameAndArtist() {
        List<TrackGroups.Album> albums = TrackGroups.albums(data);
        assertEquals(3, albums.size());
        boolean hasFirst = false;
        for (TrackGroups.Album a : albums) {
            if (a.name.equals("First")) {
                hasFirst = true;
                assertEquals(2, a.tracks.size());
                assertEquals("Alpha", a.artist);
            }
        }
        assertEquals(true, hasFirst);
    }

    @Test
    public void artistsSortedAndCounted() {
        List<TrackGroups.Artist> artists = TrackGroups.artists(data);
        assertEquals(2, artists.size());
        assertEquals("Alpha", artists.get(0).name);
        assertEquals(3, artists.get(0).tracks.size());
        assertEquals("Beta", artists.get(1).name);
        assertEquals(1, artists.get(1).tracks.size());
    }

    @Test
    public void emptyAlbumNameFallsBack() {
        List<Track> single = new ArrayList<>();
        single.add(track(9, "Gamma", "", "g"));
        List<TrackGroups.Album> albums = TrackGroups.albums(single);
        assertEquals(1, albums.size());
        assertEquals("Без альбома", albums.get(0).name);
    }

    @Test
    public void nullIsSafe() {
        assertEquals(0, TrackGroups.albums(null).size());
        assertEquals(0, TrackGroups.artists(null).size());
    }
}
