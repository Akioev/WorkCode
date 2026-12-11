package com.example.workcode;

import android.content.ContentUris;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.provider.MediaStore;
import android.util.LruCache;

import java.io.InputStream;

/** Загружает обложку трека (из MediaStore или по URL) с кэшем в памяти. */
final class AlbumArt {

    /** Кэш по строковым ключам с префиксом источника: "album:…" или "url:…". */
    private static final LruCache<String, Bitmap> CACHE = new LruCache<>(48);
    private static final Uri ALBUM_URI =
            Uri.parse("content://media/external/audio/albumart");

    private AlbumArt() {
    }

    /** Ключ локальной обложки: альбом трека и его идентификатор в медиатеке. */
    private static String albumKey(Track track) {
        return "album:" + track.album + ":" + track.id;
    }

    /** Ключ онлайн-обложки: сам URL. */
    private static String urlKey(String url) {
        return "url:" + url;
    }

    /** Обложка для трека или null, если её нет (только локальные и уже кэшированные). */
    static Bitmap load(Context context, Track track) {
        String key = albumKey(track);
        Bitmap cached = CACHE.get(key);
        if (cached != null) return cached;

        if (!track.cover.isEmpty()) {
            // Онлайн-обложку нельзя качать в главном потоке: вернём null, загрузит loadAsync.
            return null;
        }

        try {
            Uri uri = ContentUris.withAppendedId(ALBUM_URI, track.id);
            try (InputStream in = context.getContentResolver().openInputStream(uri)) {
                if (in == null) return null;
                Bitmap bitmap = BitmapFactory.decodeStream(in);
                if (bitmap != null) CACHE.put(key, bitmap);
                return bitmap;
            }
        } catch (Exception e) {
            return null;
        }
    }

    /** Асинхронная загрузка обложки: онлайн-картинку качает в фоне и отдаёт в главном потоке. */
    static void loadAsync(Context context, Track track, ImageDone done) {
        if (!track.cover.isEmpty()) {
            loadUrlAsync(track.cover, done);
            return;
        }
        String key = albumKey(track);
        Bitmap cached = CACHE.get(key);
        if (cached != null) {
            done.onImage(cached);
            return;
        }
        done.onImage(load(context, track));
    }

    /** Асинхронно скачивает обложку по URL (например, artworkUri текущего трека). */
    static void loadUrlAsync(String url, ImageDone done) {
        if (url == null || url.isEmpty()) {
            done.onImage(null);
            return;
        }
        String key = urlKey(url);
        Bitmap cached = CACHE.get(key);
        if (cached != null) {
            done.onImage(cached);
            return;
        }
        new Thread(() -> {
            Bitmap bitmap = loadUrl(url);
            if (bitmap != null) CACHE.put(key, bitmap);
            final Bitmap result = bitmap;
            new android.os.Handler(android.os.Looper.getMainLooper())
                    .post(() -> done.onImage(result));
        }, "album-art-url").start();
    }

    /** Скачивает обложку по URL (для онлайн-треков). */
    private static Bitmap loadUrl(String url) {
        try (InputStream in = new java.net.URL(url).openStream()) {
            return BitmapFactory.decodeStream(in);
        } catch (Exception e) {
            return null;
        }
    }
}
