package com.example.workcode;

import org.json.JSONArray;
import org.json.JSONObject;

/** Выбор прямого аудиопотока из streamingData ответа player. */
final class YtStreamParser {

    /** itag качественного AAC-аудио (mp4, 128 kbps). */
    private static final int ITAG_AAC = 140;

    private YtStreamParser() {
    }

    /**
     * Прямой URL без HLS: audio/mp4 (itag 140 или максимальный bitrate),
     * затем audio/webm, затем первый прогрессивный формат.
     */
    static String pick(JSONObject root) {
        if (root == null) return "";
        JSONObject streaming = root.optJSONObject("streamingData");
        if (streaming == null) return "";

        JSONArray adaptive = streaming.optJSONArray("adaptiveFormats");
        String mp4 = pickMime(adaptive, "audio/mp4");
        if (!mp4.isEmpty()) return mp4;
        String webm = pickMime(adaptive, "audio/webm");
        if (!webm.isEmpty()) return webm;
        return pickProgressive(streaming.optJSONArray("formats"));
    }

    /** Первый прогрессивный формат с непустым url (например, itag 18: mp4 со звуком). */
    static String pickProgressive(JSONArray formats) {
        if (formats == null) return "";
        for (int i = 0; i < formats.length(); i++) {
            JSONObject format = formats.optJSONObject(i);
            if (format == null) continue;
            String url = format.optString("url", "");
            if (!url.isEmpty()) return url;
        }
        return "";
    }

    /** Поток нужного mimeType с непустым url: itag 140 важнее bitrate. */
    static String pickMime(JSONArray formats, String mime) {
        if (formats == null) return "";
        String best = "";
        String preferred = "";
        long bestBitrate = -1;
        for (int i = 0; i < formats.length(); i++) {
            JSONObject format = formats.optJSONObject(i);
            if (format == null) continue;
            String mimeType = format.optString("mimeType", "");
            if (!mimeType.startsWith(mime)) continue;
            String url = format.optString("url", "");
            if (url.isEmpty()) continue;
            if (format.optInt("itag", 0) == ITAG_AAC) preferred = url;
            long bitrate = format.optLong("bitrate", 0L);
            if (bitrate > bestBitrate) {
                best = url;
                bestBitrate = bitrate;
            }
        }
        return preferred.isEmpty() ? best : preferred;
    }
}
