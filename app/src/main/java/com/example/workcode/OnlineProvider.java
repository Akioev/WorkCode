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
 * Онлайн-каталог на Internet Archive: свободная музыка полными треками (mp3),
 * а не 30-секундными превью. Данные берутся из advancedsearch и metadata API.
 */
final class OnlineProvider {

    private static final String SEARCH =
            "https://archive.org/advancedsearch.php?q=";
    private static final String META = "https://archive.org/metadata/";
    private static final String DOWNLOAD = "https://archive.org/download/";

    /** Треки короче 75 секунд и длиннее 5 минут не показываем. */
    private static final long MIN_LENGTH_MS = 75 * 1000L;
    private static final long MAX_LENGTH_MS = 5 * 60 * 1000L;

    private final Handler main = new Handler(Looper.getMainLooper());

    /** Поиск свободной музыки или популярное при пустом запросе (в фоне). */
    void fetch(String query, OnlineResult callback) {
        fetchPage(query, 1, new java.util.HashSet<>(), callback);
    }

    /** Загружает одну страницу результатов; page начинается с 1. */
    void fetchPage(String query, int page, java.util.Set<String> seen, OnlineResult callback) {
        new Thread(() -> {
            List<Track> result = new ArrayList<>();
            boolean anyProviderAnswered = false;
            // Интернет-архив отвечает на каждой странице, остальные источники только на первой.
            try {
                result.addAll(search(query, page, seen));
                anyProviderAnswered = true;
            } catch (Exception ignored) {
                // Источник недоступен: остальные продолжают работать.
            }
            if (page == 1) {
                try {
                    append(result, new AudiusProvider().search(query));
                    anyProviderAnswered = true;
                } catch (Exception ignored) {
                    // Audius недоступен.
                }
                try {
                    append(result, new OpenverseProvider().search(query));
                    anyProviderAnswered = true;
                } catch (Exception ignored) {
                    // Openverse недоступен.
                }
            }
            final boolean answered = anyProviderAnswered;
            // Мусорные названия отбрасываем, хорошие треки идут вперёд.
            final List<Track> page1 = TrackQuality.clean(result);
            main.post(() -> {
                if (answered) callback.onResult(page1);
                else callback.onError("Нет доступа к онлайн-каталогу");
            });
        }, "online-fetch").start();
    }

    private List<Track> search(String query, int page, java.util.Set<String> seen) throws Exception {
        String q = (query == null || query.trim().isEmpty())
                ? "collection:(audio_music) AND mediatype:(audio) AND format:(MP3)"
                : URLEncoder.encode(query.trim(), "UTF-8")
                        + " AND mediatype:(audio) AND format:(MP3)";

        String url = SEARCH + URLEncoder.encode(q, "UTF-8")
                + "&fl%5B%5D=identifier&fl%5B%5D=title&fl%5B%5D=creator"
                + "&rows=15&page=" + Math.max(1, page) + "&output=json";

        JSONObject root = new JSONObject(httpGet(url));
        JSONArray docs = root.getJSONObject("response").getJSONArray("docs");

        List<Track> out = new ArrayList<>();
        // Дедупликация общая на все страницы: одинаковые треки приходят из разных релизов.
        for (int i = 0; i < docs.length() && out.size() < 40; i++) {
            JSONObject doc = docs.getJSONObject(i);
            String identifier = doc.optString("identifier", "");
            if (identifier.isEmpty()) continue;
            String title = doc.optString("title", identifier);
            String creator = doc.optString("creator", "Internet Archive");
            addItemTracks(out, seen, identifier, title, creator);
        }
        return out;
    }

    /** Достаёт mp3-файлы конкретного релиза и превращает их в треки. */
    private void addItemTracks(List<Track> out, java.util.Set<String> seen,
                               String identifier, String title, String creator)
            throws Exception {
        JSONObject meta = new JSONObject(httpGet(META + identifier));
        JSONArray files = meta.optJSONArray("files");
        if (files == null) return;

        String cover = "https://archive.org/services/img/" + identifier;
        for (int f = 0; f < files.length() && out.size() < 40; f++) {
            JSONObject file = files.getJSONObject(f);
            String name = file.optString("name", "");
            String format = file.optString("format", "");
            if (!name.toLowerCase().endsWith(".mp3")) continue;
            if (!format.toLowerCase().contains("mp3")) continue;

            String trackTitle = name;
            int slash = trackTitle.lastIndexOf('/');
            if (slash >= 0) trackTitle = trackTitle.substring(slash + 1);
            int dot = trackTitle.lastIndexOf('.');
            if (dot > 0) trackTitle = trackTitle.substring(0, dot);

            // Один и тот же трек встречается в разных релизах в нескольких вариантах:
            // ключ по нормализованному названию и исполнителю.
            String key = (trackTitle + "|" + creator).toLowerCase()
                    .replaceAll("[\\s_\\-]+", " ").trim();
            if (!seen.add(key)) continue;

            long lengthMs = parseLength(file.optString("length", ""));
            if (lengthMs == 0L) {
                // Оценка по размеру при ~128 кбит/с, если поля length нет.
                try {
                    long size = Long.parseLong(file.optString("size", "0"));
                    if (size > 0) lengthMs = size * 8 / 128;
                } catch (NumberFormatException ignored) {
                    lengthMs = 0L;
                }
            }
            // Слишком короткие и слишком длинные треки пропускаем.
            if (lengthMs > 0 && (lengthMs < MIN_LENGTH_MS || lengthMs > MAX_LENGTH_MS)) continue;

            String url = DOWNLOAD + identifier + "/" + name.replace(" ", "%20");
            out.add(new Track(
                    Math.abs((identifier + name).hashCode()),
                    trackTitle,
                    creator,
                    title,
                    lengthMs,
                    url,
                    cover));
        }
    }

    /**
     * Длительность из поля length. Archive отдаёт либо секунды («136.57»),
     * либо формат «мм:сс» / «чч:мм:сс». Неизвестное значение даёт 0.
     */
    static long parseLength(String raw) {
        if (raw == null || raw.trim().isEmpty()) return 0L;
        String value = raw.trim();
        try {
            if (value.contains(":")) {
                String[] parts = value.split(":");
                long seconds = 0;
                for (String part : parts) {
                    seconds = seconds * 60 + Long.parseLong(part.trim());
                }
                return seconds * 1000L;
            }
            return (long) (Double.parseDouble(value) * 1000);
        } catch (NumberFormatException e) {
            return 0L;
        }
    }

    /** Добавляет треки другого источника, отсекая дубликаты и не подходящие по длине. */
    private void append(List<Track> out, List<Track> extra) {
        for (Track t : extra) {
            if (t.durationMs > 0 && (t.durationMs < MIN_LENGTH_MS || t.durationMs > MAX_LENGTH_MS)) {
                continue;
            }
            out.add(t);
        }
    }

    private String httpGet(String urlText) throws Exception {
        HttpURLConnection conn = (HttpURLConnection) new URL(urlText).openConnection();
        conn.setConnectTimeout(10000);
        conn.setReadTimeout(10000);
        conn.setRequestMethod("GET");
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
}
