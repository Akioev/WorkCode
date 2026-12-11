package com.example.workcode;

import org.json.JSONArray;
import org.json.JSONObject;

import java.net.URLEncoder;
import java.util.ArrayList;
import java.util.List;

/** Агрегатор Openverse: свободная музыка из Jamendo, Freesound и других источников. */
final class OpenverseProvider {

    private static final String API = "https://api.openverse.org/v1/audio/";

    List<Track> search(String query) throws Exception {
        String q = (query == null || query.trim().isEmpty()) ? "music" : query.trim();
        String url = API + "?q=" + URLEncoder.encode(q, "UTF-8") + "&page_size=20";
        JSONObject root = new JSONObject(Http.get(url));
        JSONArray results = root.optJSONArray("results");
        List<Track> out = new ArrayList<>();
        if (results == null) return out;

        for (int i = 0; i < results.length(); i++) {
            JSONObject o = results.getJSONObject(i);
            String audio = o.optString("url", "");
            if (audio.isEmpty()) continue;
            String title = o.optString("title", "Без названия");
            String creator = o.optString("creator", "Openverse");
            String source = o.optString("source", "Openverse");
            String thumb = o.optString("thumbnail", "");
            out.add(new Track(
                    Math.abs(o.optString("id", "" + i).hashCode()),
                    title,
                    creator,
                    source,
                    0L,
                    audio,
                    thumb));
        }
        return out;
    }
}
