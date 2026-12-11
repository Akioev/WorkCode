package com.example.workcode;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Разбор ответов InnerTube в треки: поиск, чарты, радио и библиотека. */
final class YtTrackParser {

    /** Максимум 5 минут: часовые миксы, стримы и подкасты не показываем. */
    static final long MAX_TRACK_DURATION_MS = 5L * 60L * 1000L;

    private YtTrackParser() {
    }

    /** Слишком длинный трек (строго больше 5 минут) для онлайн-ленты. */
    static boolean tooLong(long durationMs) {
        return durationMs > MAX_TRACK_DURATION_MS;
    }

    // --- элементы списков ---

    /** Треки из musicResponsiveListItemRenderer (поиск, чарты, библиотека). */
    static List<Track> fromResponsiveList(JSONObject root) {
        return fromRenderers(YtJson.findAll(root, "musicResponsiveListItemRenderer"));
    }

    /** Треки из playlistPanelVideoRenderer (радио «Моей волны»). */
    static List<Track> fromPlaylistPanel(JSONObject root) {
        List<Track> out = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        for (JSONObject renderer : YtJson.findAll(root, "playlistPanelVideoRenderer")) {
            String videoId = renderer.optString("videoId", "");
            if (!validId(videoId) || !seen.add(videoId)) continue;
            String title = YtJson.text(renderer.optJSONObject("title"));
            List<String> byline = textParts(renderer.optJSONObject("longBylineText"));
            if (byline.isEmpty()) byline = textParts(renderer.optJSONObject("shortBylineText"));
            String artist = artistOf(byline);
            long duration = YtJson.durationMs(YtJson.text(renderer.optJSONObject("lengthText")));
            if (tooLong(duration)) continue;
            String cover = thumbnailOf(renderer);
            out.add(track(videoId, title, artist, duration, cover));
        }
        return out;
    }

    /** Треки из videoRenderer — резервный поиск по www.youtube.com. */
    static List<Track> fromVideoRenderers(JSONObject root) {
        List<Track> out = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        for (JSONObject renderer : YtJson.findAll(root, "videoRenderer")) {
            String videoId = renderer.optString("videoId", "");
            if (!validId(videoId) || !seen.add(videoId)) continue;
            String title = firstRun(renderer.optJSONObject("title"));
            String artist = firstRun(renderer.optJSONObject("ownerText"));
            long duration = YtJson.durationMs(
                    renderer.optJSONObject("lengthText") == null ? ""
                            : renderer.optJSONObject("lengthText").optString("simpleText", ""));
            // Пустая длительность = стрим или плейлист: не показываем.
            if (duration <= 0 || tooLong(duration)) continue;
            String cover = thumbnailOf(renderer);
            out.add(track(videoId, title, artist, duration, cover));
        }
        return out;
    }

    /** Длительность двухрядного элемента: подпись содержит mm:ss или h:mm:ss. */
    private static String durationText(JSONObject renderer) {
        for (String part : textParts(renderer.optJSONObject("subtitle"))) {
            if (YtJson.isDuration(part)) return part;
        }
        return "";
    }

    /** Первый текст раннера: runs[0].text или simpleText. */
    private static String firstRun(JSONObject runner) {
        if (runner == null) return "";
        JSONArray runs = runner.optJSONArray("runs");
        if (runs != null && runs.length() > 0) {
            JSONObject run = runs.optJSONObject(0);
            if (run != null) return run.optString("text", "");
        }
        return runner.optString("simpleText", "");
    }

    /** Двухрядные элементы (musicTwoRowItemRenderer) — альбомы, плейлисты, исполнители. */    static List<Track> fromTwoRowItems(JSONObject root) {
        List<Track> out = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        for (JSONObject renderer : YtJson.findAll(root, "musicTwoRowItemRenderer")) {
            String videoId = YtJson.watchVideoId(renderer);
            if (!validId(videoId) || !seen.add(videoId)) continue;
            String title = YtJson.text(renderer.optJSONObject("title"));
            List<String> subtitle = textParts(renderer.optJSONObject("subtitle"));
            String artist = artistOf(subtitle);
            long duration = YtJson.durationMs(durationText(renderer));
            if (tooLong(duration)) continue;
            String cover = thumbnailOf(renderer);
            out.add(track(videoId, title, artist, 0L, cover));
        }
        return out;
    }

    // --- общий разбор элемента ---

    private static List<Track> fromRenderers(List<JSONObject> renderers) {
        List<Track> out = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        for (JSONObject renderer : renderers) {
            String videoId = videoIdOf(renderer);
            if (!validId(videoId) || !seen.add(videoId)) continue;
            String title = YtJson.flexText(renderer, 0);
            List<String> parts = YtJson.flexParts(renderer, 1);
            String artist = artistOf(parts);
            long duration = durationOf(renderer, parts);
            if (tooLong(duration)) continue;
            String cover = thumbnailOf(renderer);
            out.add(track(videoId, title, artist, duration, cover));
        }
        return out;
    }

    /** videoId из playlistItemData, overlay или flexColumns. */
    private static String videoIdOf(JSONObject renderer) {
        JSONObject item = renderer.optJSONObject("playlistItemData");
        if (item != null) {
            String id = item.optString("videoId", "");
            if (validId(id)) return id;
        }
        String id = YtJson.watchVideoId(renderer.optJSONObject("overlay"));
        if (validId(id)) return id;
        id = YtJson.watchVideoId(renderer.optJSONObject("flexColumns"));
        return validId(id) ? id : "";
    }

    /** Исполнитель: первый текст колонки, кроме разделителя и длительности. */
    private static String artistOf(List<String> parts) {
        for (String part : parts) {
            String text = part == null ? "" : part.trim();
            if (text.isEmpty()) continue;
            if (text.equals("•") || text.equals("·") || text.equals("-")) continue;
            if (YtJson.isDuration(text)) continue;
            if (text.matches("\\d{4}")) continue;
            if (text.equals("Album") || text.equals("Single") || text.equals("EP")) continue;
            return text;
        }
        return "YouTube Music";
    }

    private static long durationOf(JSONObject renderer, List<String> parts) {
        for (String part : parts) {
            if (YtJson.isDuration(part)) return YtJson.durationMs(part);
        }
        JSONObject fixed = renderer.optJSONObject("fixedColumns");
        if (fixed != null) {
            JSONObject column = fixed.optJSONObject("0");
            if (column != null) {
                JSONObject text = column.optJSONObject("musicResponsiveListItemFixedColumnRenderer");
                if (text != null) {
                    return YtJson.durationMs(YtJson.text(text.optJSONObject("text")));
                }
            }
        }
        return 0L;
    }

    // --- обложка ---

    /** Самый крупный url из thumbnail.musicThumbnailRenderer.thumbnail.thumbnails. */
    static String thumbnailOf(JSONObject renderer) {
        JSONObject thumbnail = renderer.optJSONObject("thumbnail");
        if (thumbnail == null) return "";
        JSONObject music = thumbnail.optJSONObject("musicThumbnailRenderer");
        if (music == null) return "";
        JSONObject inner = music.optJSONObject("thumbnail");
        if (inner == null) return "";
        JSONArray sizes = inner.optJSONArray("thumbnails");
        if (sizes == null) return "";
        String best = "";
        int bestWidth = -1;
        for (int i = 0; i < sizes.length(); i++) {
            JSONObject size = sizes.optJSONObject(i);
            if (size == null) continue;
            String url = size.optString("url", "");
            int width = size.optInt("width", 0);
            if (!url.isEmpty() && width >= bestWidth) {
                best = url;
                bestWidth = width;
            }
        }
        return upgradeCover(best);
    }

    /** Обложка lh3.googleusercontent.com: просим крупный размер вместо 60x60. */
    static String upgradeCover(String url) {
        if (url == null || url.isEmpty()) return "";
        if (!url.contains("lh3.googleusercontent.com")) return url;
        return url.replaceAll("=w\\d+-h\\d+", "=w544-h544");
    }

    // --- вспомогательное ---

    private static List<String> textParts(JSONObject runner) {
        List<String> out = new ArrayList<>();
        if (runner == null) return out;
        JSONArray runs = runner.optJSONArray("runs");
        if (runs == null) {
            String simple = runner.optString("simpleText", "");
            if (!simple.isEmpty()) out.add(simple);
            return out;
        }
        for (int i = 0; i < runs.length(); i++) {
            JSONObject run = runs.optJSONObject(i);
            if (run != null) out.add(run.optString("text", "").trim());
        }
        return out;
    }

    static boolean validId(String videoId) {
        return videoId != null && videoId.length() == 11 && videoId.matches("[A-Za-z0-9_-]+");
    }

    /** Резервная обложка: mqdefault (16:9 без чёрных полей) вместо hqdefault. */
    static String fallbackCover(String videoId) {
        return "https://i.ytimg.com/vi/" + videoId + "/mqdefault.jpg";
    }

    /** Трек YouTube Music: ID yt_&lt;videoId&gt;, источник ytmusic://&lt;videoId&gt;. */
    static Track track(String videoId, String title, String artist, long durationMs,
                       String cover) {
        String coverUrl = cover == null ? "" : cover.trim();
        if (!coverUrl.startsWith("http")) {
            coverUrl = fallbackCover(videoId);
        }
        return new Track(ytTrackId(videoId), title, artist, "YouTube Music", durationMs,
                "ytmusic://" + videoId, coverUrl);
    }

    /** ID трека для избранного и уведомления: yt_&lt;videoId&gt;. */
    static long ytTrackId(String videoId) {
        return Math.abs(("yt_" + videoId).hashCode());
    }

    /** videoId из ytmusic://&lt;videoId&gt; или пустая строка. */
    static String videoIdOf(String url) {
        if (url == null || !url.startsWith("ytmusic://")) return "";
        String id = url.substring("ytmusic://".length());
        return validId(id) ? id : "";
    }
}
