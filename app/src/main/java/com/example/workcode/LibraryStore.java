package com.example.workcode;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Плейлисты, избранное и недавние треки (хранятся в SharedPreferences). */
final class LibraryStore {

    private static final String FILE = "wave_library";
    private static final String KEY_FAVORITES = "favorites";
    private static final String KEY_RECENT = "recent";
    private static final String PLAYLIST_PREFIX = "playlist_";
    private static final String PLAYLIST_NAMES = "playlist_names";
    private static final int MAX_RECENT = 20;

    private final SharedPreferences sp;

    LibraryStore(Context context) {
        sp = context.getSharedPreferences(FILE, Context.MODE_PRIVATE);
    }

    // --- избранное ---

    boolean isFavorite(long trackId) {
        return ids(KEY_FAVORITES).contains(trackId);
    }

    void toggleFavorite(long trackId) {
        List<Long> list = ids(KEY_FAVORITES);
        if (!list.remove(Long.valueOf(trackId))) list.add(trackId);
        saveIds(KEY_FAVORITES, list);
    }

    List<Long> favorites() {
        return ids(KEY_FAVORITES);
    }

    // --- недавние ---

    void addRecent(long trackId) {
        List<Long> list = ids(KEY_RECENT);
        list.remove(Long.valueOf(trackId));
        list.add(0, trackId);
        while (list.size() > MAX_RECENT) list.remove(list.size() - 1);
        saveIds(KEY_RECENT, list);
    }

    List<Long> recent() {
        return ids(KEY_RECENT);
    }

    // --- плейлисты ---

    /** Названия плейлистов в порядке создания. */
    List<String> playlistNames() {
        String raw = sp.getString(PLAYLIST_NAMES, "");
        List<String> out = new ArrayList<>();
        if (raw == null || raw.isEmpty()) return out;
        for (String s : raw.split("\u001f")) {
            if (!s.isEmpty()) out.add(s);
        }
        return out;
    }

    void createPlaylist(String name) {
        if (name == null || name.trim().isEmpty()) return;
        String clean = name.trim();
        List<String> names = playlistNames();
        if (names.contains(clean)) return;
        names.add(clean);
        saveNames(names);
    }

    void deletePlaylist(String name) {
        List<String> names = playlistNames();
        names.remove(name);
        saveNames(names);
        sp.edit().remove(PLAYLIST_PREFIX + name).apply();
        forgetRecentPlaylist(name);
    }

    /** Переименовывает плейлист, сохраняя его треки. */
    void renamePlaylist(String from, String to) {
        if (from == null || to == null) return;
        String clean = to.trim();
        if (clean.isEmpty() || clean.equals(from)) return;
        List<String> names = playlistNames();
        int index = names.indexOf(from);
        if (index < 0) return;
        if (names.contains(clean)) return;
        List<Long> tracks = playlistTracks(from);
        names.set(index, clean);
        saveNames(names);
        saveIds(PLAYLIST_PREFIX + clean, tracks);
        sp.edit().remove(PLAYLIST_PREFIX + from).apply();
    }

    List<Long> playlistTracks(String name) {
        return ids(PLAYLIST_PREFIX + name);
    }

    void addToPlaylist(String name, long trackId) {
        List<Long> list = playlistTracks(name);
        if (!list.contains(trackId)) list.add(trackId);
        saveIds(PLAYLIST_PREFIX + name, list);
    }

    void removeFromPlaylist(String name, long trackId) {
        List<Long> list = playlistTracks(name);
        list.remove(Long.valueOf(trackId));
        saveIds(PLAYLIST_PREFIX + name, list);
    }

    /** Все плейлисты с их треками. */
    Map<String, List<Long>> allPlaylists() {
        Map<String, List<Long>> out = new LinkedHashMap<>();
        for (String name : playlistNames()) {
            out.put(name, playlistTracks(name));
        }
        return out;
    }

    // --- сохранённые настройки ---

    private static final String KEY_COLLECTION_VIEW = "collection_view_list";
    private static final String KEY_COLLECTION_FILTER = "collection_filter";

    /** Выбран вид «Коллекции»: true — список, false — сетка. */
    boolean collectionListMode() {
        return sp.getBoolean(KEY_COLLECTION_VIEW, false);
    }

    void setCollectionListMode(boolean listMode) {
        sp.edit().putBoolean(KEY_COLLECTION_VIEW, listMode).apply();
    }

    /** Выбранный фильтр «Коллекции»: 0 плейлисты, 1 альбомы, 2 исполнители. */
    int collectionFilter() {
        return sp.getInt(KEY_COLLECTION_FILTER, 0);
    }

    void setCollectionFilter(int filter) {
        sp.edit().putInt(KEY_COLLECTION_FILTER, filter).apply();
    }

    // --- недавно прослушанные плейлисты ---

    private static final String KEY_RECENT_PLAYLISTS = "recent_playlists";
    private static final int MAX_RECENT_PLAYLISTS = 6;

    /** Последний прослушанный плейлист встаёт в начало (без дубликатов). */
    void recordRecentPlaylist(String playlistId) {
        if (playlistId == null) return;
        String clean = playlistId.trim();
        if (clean.isEmpty() || "Избранное".equals(clean)) return;
        if (!playlistNames().contains(clean)) return;
        List<String> recent = getRecentPlaylistIds();
        recent.remove(clean);
        recent.add(0, clean);
        while (recent.size() > MAX_RECENT_PLAYLISTS) recent.remove(recent.size() - 1);
        sp.edit().putString(KEY_RECENT_PLAYLISTS, String.join("\u001f", recent)).apply();
    }

    /** ID недавних плейлистов от свежих к старым; удалённые отфильтрованы. */
    List<String> getRecentPlaylistIds() {
        List<String> out = new ArrayList<>();
        String raw = sp.getString(KEY_RECENT_PLAYLISTS, "");
        if (raw == null || raw.isEmpty()) return out;
        List<String> existing = playlistNames();
        for (String s : raw.split("\u001f")) {
            if (!s.isEmpty() && existing.contains(s) && !out.contains(s)) out.add(s);
        }
        return out;
    }

    private void forgetRecentPlaylist(String playlistId) {
        List<String> recent = getRecentPlaylistIds();
        if (recent.remove(playlistId)) {
            sp.edit().putString(KEY_RECENT_PLAYLISTS, String.join("\u001f", recent)).apply();
        }
    }

    // --- кэш метаданных треков ---

    private static final String TRACK_PREFIX = "track_";
    private static final String KEY_SEARCH_HISTORY = "search_history";
    private static final int MAX_SEARCH_HISTORY = 6;

    /** Последние поисковые запросы: новые сверху, без дубликатов. */
    List<String> getSearchHistory() {
        List<String> out = new ArrayList<>();
        String raw = sp.getString(KEY_SEARCH_HISTORY, "");
        if (raw == null || raw.isEmpty()) return out;
        for (String s : raw.split("\u001f")) {
            if (!s.isEmpty()) out.add(s);
        }
        return out;
    }

    void addSearchQuery(String query) {
        if (query == null) return;
        String clean = query.trim();
        if (clean.isEmpty()) return;
        List<String> history = getSearchHistory();
        history.remove(clean);
        history.add(0, clean);
        while (history.size() > MAX_SEARCH_HISTORY) history.remove(history.size() - 1);
        sp.edit().putString(KEY_SEARCH_HISTORY, String.join("\u001f", history)).apply();
    }

    void clearSearchHistory() {
        sp.edit().remove(KEY_SEARCH_HISTORY).apply();
    }


    /**
     * Запоминает метаданные трека (включая онлайн-треки), чтобы избранное и плейлисты
     * находили его после перезапуска: в медиатеке устройства онлайн-трека нет.
     */
    void cacheTrack(Track track) {
        if (track == null) return;
        String value = track.title + "\u001f" + track.artist + "\u001f" + track.album
                + "\u001f" + track.durationMs + "\u001f" + track.data + "\u001f" + track.cover;
        sp.edit().putString(TRACK_PREFIX + track.id, value).apply();
    }

    /** Все идентификаторы закэшированных треков. */
    List<Long> cachedIds() {
        List<Long> out = new ArrayList<>();
        for (String key : sp.getAll().keySet()) {
            if (!key.startsWith(TRACK_PREFIX)) continue;
            try {
                out.add(Long.parseLong(key.substring(TRACK_PREFIX.length())));
            } catch (NumberFormatException ignored) {
                // битый ключ пропускаем
            }
        }
        return out;
    }

    /** Сохранённый ранее трек по идентификатору или null. */
    Track cachedTrack(long id) {
        String raw = sp.getString(TRACK_PREFIX + id, "");
        if (raw == null || raw.isEmpty()) return null;
        String[] parts = raw.split("\u001f", -1);
        if (parts.length < 6) return null;
        long duration;
        try {
            duration = Long.parseLong(parts[3]);
        } catch (NumberFormatException e) {
            duration = 0L;
        }
        return new Track(id, parts[0], parts[1], parts[2], duration, parts[4], parts[5]);
    }

    // --- сериализация ---

    private List<Long> ids(String key) {
        List<Long> out = new ArrayList<>();
        String raw = sp.getString(key, "");
        if (raw == null || raw.isEmpty()) return out;
        for (String part : raw.split(",")) {
            try {
                out.add(Long.parseLong(part.trim()));
            } catch (NumberFormatException ignored) {
                // пропускаем битые записи
            }
        }
        return out;
    }

    private void saveIds(String key, List<Long> list) {
        StringBuilder sb = new StringBuilder();
        for (Long id : list) {
            if (sb.length() > 0) sb.append(',');
            sb.append(id);
        }
        sp.edit().putString(key, sb.toString()).apply();
    }

    private void saveNames(List<String> names) {
        sp.edit().putString(PLAYLIST_NAMES, String.join("\u001f", names)).apply();
    }

    /** Для тестов: разбор строки идентификаторов. */
    static List<Long> parseIds(String raw) {
        List<Long> out = new ArrayList<>();
        if (raw == null || raw.isEmpty()) return out;
        for (String part : raw.split(",")) {
            try {
                out.add(Long.parseLong(part.trim()));
            } catch (NumberFormatException ignored) {
                // пропускаем
            }
        }
        return out;
    }

    /** Для тестов: сериализация идентификаторов. */
    static String joinIds(List<Long> ids) {
        String[] parts = new String[ids.size()];
        for (int i = 0; i < ids.size(); i++) parts[i] = String.valueOf(ids.get(i));
        return String.join(",", Arrays.asList(parts));
    }
}
