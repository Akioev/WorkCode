package com.example.workcode;

import android.content.Context;
import android.database.Cursor;
import android.net.Uri;
import android.provider.MediaStore;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/** Читает аудиофайлы устройства через MediaStore. */
final class MediaLibrary {

    private MediaLibrary() {
    }

    /** Все треки, отсортированные по исполнителю и названию. */
    static List<Track> load(Context context) {
        List<Track> tracks = new ArrayList<>();
        String[] projection = {
                MediaStore.Audio.Media._ID,
                MediaStore.Audio.Media.TITLE,
                MediaStore.Audio.Media.ARTIST,
                MediaStore.Audio.Media.ALBUM,
                MediaStore.Audio.Media.DURATION
        };
        try (Cursor cursor = context.getContentResolver().query(
                MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                projection,
                MediaStore.Audio.Media.IS_MUSIC + " != 0",
                null,
                null)) {
            if (cursor == null) return tracks;
            int idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID);
            int titleCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE);
            int artistCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST);
            int albumCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM);
            int durCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION);
            while (cursor.moveToNext()) {
                long id = cursor.getLong(idCol);
                // На Android 10+ путь к файлу недоступен: играем по content-URI.
                Uri uri = android.content.ContentUris.withAppendedId(
                        MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, id);
                tracks.add(new Track(
                        id,
                        cursor.getString(titleCol),
                        cursor.getString(artistCol),
                        cursor.getString(albumCol),
                        cursor.getLong(durCol),
                        uri.toString()));
            }
        } catch (RuntimeException e) {
            // Нет разрешения или медиатека недоступна.
            return tracks;
        }
        Collections.sort(tracks, Comparator
                .comparing((Track t) -> t.artist.toLowerCase())
                .thenComparing(t -> t.title.toLowerCase()));
        return tracks;
    }
}
