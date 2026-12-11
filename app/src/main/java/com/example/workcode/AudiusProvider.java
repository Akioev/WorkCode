package com.example.workcode;

import org.json.JSONArray;
import org.json.JSONObject;

import java.net.URLEncoder;
import java.util.ArrayList;
import java.util.List;

/** Каталог Audius: свободная музыка полноценными треками. */
final class AudiusProvider {

    private static final String API = "https://api.audius.co/v1";
    private static final String APP = "WavePlayer";

    /** Треки по запросу (пустой запрос даёт популярное). */
    List<Track> search(String query) throws Exception {
        String q = (query == null || query.trim().isEmpty()) ? "music" : query.trim();
        String url = API + "/tracks/search?query=" + URLEncoder.encode(q, "UTF-8")
                + "&app_name=" + APP + "&limit=25";
        JSONObject root = new JSONObject(Http.get(url));
        JSONArray data = root.optJSONArray("data");
        List<Track> out = new ArrayList<>();
        if (data == null) return out;

        for (int i = 0; i < data.length(); i++) {
            JSONObject o = data.getJSONObject(i);
            String id = o.optString("id", "");
            String title = o.optString("title", "Без названия");
            if (id.isEmpty()) continue;

            String artist = "Audius";
            JSONObject user = o.optJSONObject("user");
            String cover = "";
            if (user != null) {
                artist = user.optString("name", artist);
                cover = user.optString("profile_picture", "");
                if (cover.isEmpty()) cover = user.optString("profile_picture_1000x1000", "");
            }
            long durationMs = (long) o.optDouble("duration", 0) * 1000L;
            // Полный стрим, а не превью.
            String stream = API + "/tracks/" + id + "/stream?app_name=" + APP;
            out.add(new Track(Math.abs(id.hashCode()), title, artist, "Audius",
                    durationMs, stream, cover));
        }
        return out;
    }
}
