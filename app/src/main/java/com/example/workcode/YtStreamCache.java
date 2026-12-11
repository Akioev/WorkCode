package com.example.workcode;

import java.util.HashMap;
import java.util.Map;

/**
 * Кэш разрешённых потоков в памяти: ссылка googlevideo живёт ограниченное время,
 * поэтому храним её 90 минут.
 */
final class YtStreamCache {

    private static final long TTL_MS = 90L * 60L * 1000L;

    private static final Map<String, Entry> ENTRIES = new HashMap<>();

    private YtStreamCache() {
    }

    static synchronized YtResolvedStream get(String videoId) {
        if (videoId == null) return null;
        Entry entry = ENTRIES.get(videoId);
        if (entry == null) return null;
        if (System.currentTimeMillis() - entry.time > TTL_MS) {
            ENTRIES.remove(videoId);
            return null;
        }
        return entry.stream;
    }

    static synchronized void put(String videoId, YtResolvedStream stream) {
        if (videoId == null || stream == null || !stream.isValid()) return;
        ENTRIES.put(videoId, new Entry(stream, System.currentTimeMillis()));
    }

    static synchronized void clear() {
        ENTRIES.clear();
    }

    /** Ссылка протухла (HTTP 403): выбрасываем её, чтобы взять свежую. */
    static synchronized void invalidate(String videoId) {
        if (videoId == null) return;
        ENTRIES.remove(videoId);
    }

    /** Запись кэша: поток и время получения. */
    private static final class Entry {
        final YtResolvedStream stream;
        final long time;

        Entry(YtResolvedStream stream, long time) {
            this.stream = stream;
            this.time = time;
        }
    }
}
