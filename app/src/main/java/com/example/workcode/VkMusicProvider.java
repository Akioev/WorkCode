package com.example.workcode;

import android.os.Handler;
import android.os.Looper;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * Запросы к VK API: сеть в фоновом потоке, ответ в главном.
 * Токен и User-Agent берутся из {@link VkAuthStore}.
 */
final class VkMusicProvider {

    private static final String API = "https://api.vk.com/method/";
    private static final String VERSION = "5.131";

    /** Префикс ID треков VK: vk_&lt;owner_id&gt;_&lt;id&gt;. */
    static final String TRACK_PREFIX = "vk_";

    private final VkAuthStore auth;
    private final Handler main = new Handler(Looper.getMainLooper());

    VkMusicProvider(VkAuthStore auth) {
        this.auth = auth;
    }

    String token() {
        return auth.accessToken();
    }

    String userId() {
        return auth.userId();
    }

    // --- методы API ---

    /** Проверяет токен и возвращает имя и аватар пользователя. */
    void fetchProfile(String token, VkCallback<VkProfile> callback) {
        String t = token == null || token.isEmpty() ? auth.accessToken() : token;
        if (t == null || t.isEmpty()) {
            main.post(() -> callback.onError("Войдите в VK Музыку"));
            return;
        }
        request("users.get", "fields=photo_100", t, json -> {
            JSONArray array = json.optJSONArray("response");
            if (array == null || array.length() == 0) return null;
            JSONObject user = array.optJSONObject(0);
            if (user == null) return null;
            String name = (user.optString("first_name", "") + " "
                    + user.optString("last_name", "")).trim();
            return new VkProfile(user.optString("id", auth.userId()), name,
                    user.optString("photo_100", ""));
        }, callback);
    }

    /** Мои аудиозаписи с постраничной подгрузкой. */
    void getMyAudio(int offset, int count, VkCallback<List<Track>> callback) {
        request("audio.get", "owner_id=" + userId() + "&offset=" + offset + "&count=" + count,
                auth.accessToken(), VkMusicProvider::parseTracks, callback);
    }

    /** Поиск по каталогу VK. */
    void searchAudio(String query, int offset, int count, VkCallback<List<Track>> callback) {
        String q = query == null ? "" : query.trim();
        String params = "q=" + encode(q) + "&auto_complete=1&sort=2&offset=" + offset
                + "&count=" + count;
        request("audio.search", params, auth.accessToken(),
                VkMusicProvider::parseTracks, callback);
    }

    /** Рекомендации VK. */
    void getRecommendations(int count, VkCallback<List<Track>> callback) {
        request("audio.getRecommendations", "count=" + count + "&user_id=" + userId(),
                auth.accessToken(), VkMusicProvider::parseTracks, callback);
    }

    /** Плейлисты пользователя. */
    void getPlaylists(VkCallback<List<VkPlaylist>> callback) {
        request("audio.getPlaylists", "owner_id=" + userId() + "&count=50",
                auth.accessToken(), VkMusicProvider::parsePlaylists, callback);
    }

    /** Треки конкретного плейлиста. */
    void getPlaylistTracks(String ownerId, String playlistId, String accessKey,
                           VkCallback<List<Track>> callback) {
        String params = "owner_id=" + ownerId + "&album_id=" + playlistId + "&count=600";
        if (accessKey != null && !accessKey.isEmpty()) params += "&access_key=" + accessKey;
        request("audio.get", params, auth.accessToken(),
                VkMusicProvider::parseTracks, callback);
    }

    // --- парсинг ---

    /** Массив треков из ответа VK: []{id, owner_id, title, artist, duration, url, album}. */
    static List<Track> parseTracks(JSONObject json) {
        List<Track> out = new ArrayList<>();
        JSONArray array = tracksArray(json);
        if (array == null) return out;
        for (int i = 0; i < array.length(); i++) {
            Track track = parseTrack(array.optJSONObject(i));
            if (track != null) out.add(track);
        }
        return out;
    }

    /** audio.get отдаёт объект {count, items}, старые методы — массив. */
    private static JSONArray tracksArray(JSONObject json) {
        if (json == null) return null;
        Object response = json.opt("response");
        if (response instanceof JSONArray) return (JSONArray) response;
        if (response instanceof JSONObject) {
            JSONObject object = (JSONObject) response;
            JSONArray items = object.optJSONArray("items");
            return items == null ? object.optJSONArray("audios") : items;
        }
        return null;
    }

    /** Один трек; недоступные по правам (пустой url) и длиннее 5 минут пропускаются. */
    static Track parseTrack(JSONObject o) {
        if (o == null) return null;
        String url = o.optString("url", "");
        if (url.isEmpty()) return null;
        double durationSec = o.optDouble("duration", 0);
        if (durationSec > 300) return null;
        String ownerId = o.optString("owner_id", "0");
        String id = o.optString("id", "0");
        String title = o.optString("title", "Без названия");
        String artist = o.optString("artist", "VK Музыка");
        long durationMs = (long) durationSec * 1000L;
        String album = albumTitleOf(o);
        return new Track(vkTrackId(ownerId, id), title, artist, album, durationMs, url,
                coverOf(o));
    }

    /** Внутренний ID трека VK: закодирован в hashCode строки vk_&lt;owner&gt;_&lt;id&gt;. */
    static long vkTrackId(String ownerId, String id) {
        return Math.abs((TRACK_PREFIX + ownerId + "_" + id).hashCode());
    }

    /** Строковый ID трека VK — он же ключ для поиска трека в медиатеке. */
    static String vkTrackKey(String ownerId, String id) {
        return TRACK_PREFIX + ownerId + "_" + id;
    }

    /** Обложка из album.thumb: photo_300, иначе photo_270 / photo_600. */
    private static String coverOf(JSONObject o) {
        JSONObject album = o.optJSONObject("album");
        if (album == null) return "";
        JSONObject thumb = album.optJSONObject("thumb");
        if (thumb == null) return album.optString("thumb", "");
        String cover = thumb.optString("photo_300", "");
        if (cover.isEmpty()) cover = thumb.optString("photo_270", "");
        if (cover.isEmpty()) cover = thumb.optString("photo_600", "");
        return cover;
    }

    /** Название альбома, если VK его прислал. */
    private static String albumTitleOf(JSONObject o) {
        JSONObject album = o.optJSONObject("album");
        return album == null ? "" : album.optString("title", "");
    }

    /** Плейлисты VK: id, заголовок, число треков, обложка. */
    static List<VkPlaylist> parsePlaylists(JSONObject json) {
        List<VkPlaylist> out = new ArrayList<>();
        JSONArray array = tracksArray(json);
        if (array == null) return out;
        for (int i = 0; i < array.length(); i++) {
            JSONObject o = array.optJSONObject(i);
            if (o == null) continue;
            String cover = "";
            JSONObject photo = o.optJSONObject("photo");
            if (photo != null) cover = photo.optString("photo_300", photo.optString("photo_270", ""));
            out.add(new VkPlaylist(
                    o.optString("owner_id", ""),
                    o.optString("id", ""),
                    o.optString("access_key", ""),
                    o.optString("title", "Плейлист"),
                    o.optInt("count", 0),
                    cover));
        }
        return out;
    }

    // --- сеть ---

    /** Запрос в фоне; результат приходит в главном потоке. */
    private <T> void request(String method, String params, String token,
                            VkParser<T> parser, VkCallback<T> callback) {
        if (token == null || token.isEmpty()) {
            callback.onError("Войдите в VK Музыку");
            return;
        }
        new Thread(() -> {
            try {
                String url = API + method + "?" + params + "&access_token="
                        + encode(token) + "&v=" + VERSION;
                JSONObject root = new JSONObject(httpGet(url));
                JSONObject error = root.optJSONObject("error");
                if (error != null) {
                    String message = describeError(error.optInt("error_code", 0),
                            error.optString("error_msg", ""));
                    main.post(() -> callback.onError(message));
                    return;
                }
                T result = parser.parse(root);
                if (result == null) {
                    main.post(() -> callback.onError("VK вернул пустой ответ"));
                    return;
                }
                main.post(() -> callback.onSuccess(result));
            } catch (Exception e) {
                main.post(() -> callback.onError("Нет связи с VK Музыкой"));
            }
        }, "vk-fetch").start();
    }

    /** Сообщение об ошибке VK API: код сервера и его текст плюс понятная подсказка. */
    static String describeError(int code, String raw) {
        String detail = raw == null ? "" : raw.trim();
        String hint;
        switch (code) {
            case 3:
                hint = "метод недоступен для этого токена";
                break;
            case 5:
                hint = "токен истёк — войдите заново";
                break;
            case 14:
                hint = "Требуется капча";
                break;
            case 15:
            case 201:
                hint = "нет доступа к аудио";
                break;
            case 6:
                hint = "слишком много запросов";
                break;
            case 100:
                hint = "неверные параметры запроса";
                break;
            default:
                hint = detail.isEmpty() ? "ошибка VK API" : detail;
                break;
        }
        String text = hint;
        if (!detail.isEmpty() && !detail.equalsIgnoreCase(hint)) {
            text = hint + " (" + detail + ")";
        }
        return "VK #" + code + ": " + text;
    }

    private String httpGet(String urlText) throws Exception {
        HttpURLConnection conn = (HttpURLConnection) new URL(urlText).openConnection();
        conn.setConnectTimeout(10000);
        conn.setReadTimeout(15000);
        conn.setRequestMethod("GET");
        conn.setRequestProperty("User-Agent", auth.userAgent());
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8))) {
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) sb.append(line);
            return sb.toString();
        } finally {
            conn.disconnect();
        }
    }

    private static String encode(String value) {
        try {
            return URLEncoder.encode(value, "UTF-8");
        } catch (Exception e) {
            return "";
        }
    }
}
