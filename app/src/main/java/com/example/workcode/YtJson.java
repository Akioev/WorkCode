package com.example.workcode;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/** Обход InnerTube JSON: сбор всех объектов с заданным ключом и текст раннеров. */
final class YtJson {

    private YtJson() {
    }

    /** Все объекты, у которых есть ключ {@code key}, в порядке появления в дереве. */
    static List<JSONObject> findAll(JSONObject root, String key) {
        List<JSONObject> out = new ArrayList<>();
        walk(root, key, out);
        return out;
    }

    private static void walk(Object node, String key, List<JSONObject> out) {
        if (node instanceof JSONObject) {
            JSONObject object = (JSONObject) node;
            JSONObject match = object.optJSONObject(key);
            if (match != null) out.add(match);
            Iterator<String> names = object.keys();
            while (names.hasNext()) {
                walk(object.opt(names.next()), key, out);
            }
        } else if (node instanceof JSONArray) {
            JSONArray array = (JSONArray) node;
            for (int i = 0; i < array.length(); i++) {
                walk(array.opt(i), key, out);
            }
        }
    }

    /** Простой текст раннера: {"runs":[{"text":"..."}]} или {"simpleText":"..."}. */
    static String text(JSONObject runner) {
        if (runner == null) return "";
        JSONArray runs = runner.optJSONArray("runs");
        if (runs != null) {
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < runs.length(); i++) {
                JSONObject run = runs.optJSONObject(i);
                if (run != null) sb.append(run.optString("text", ""));
            }
            return sb.toString().trim();
        }
        return runner.optString("simpleText", "").trim();
    }

    /** Текст i-й flex-колонки элемента списка. */
    static String flexText(JSONObject renderer, int index) {
        JSONObject columns = renderer.optJSONObject("flexColumns");
        if (columns == null) return "";
        JSONObject column = columns.optJSONObject("" + index);
        if (column == null) return "";
        JSONObject rendererText = column.optJSONObject("musicResponsiveListItemFlexColumnRenderer");
        if (rendererText == null) return "";
        return text(rendererText.optJSONObject("text"));
    }

    /** Отдельные части текста колонки (исполнитель и разделители приходят раздельно). */
    static List<String> flexParts(JSONObject renderer, int index) {
        List<String> out = new ArrayList<>();
        JSONObject columns = renderer.optJSONObject("flexColumns");
        if (columns == null) return out;
        JSONObject column = columns.optJSONObject("" + index);
        if (column == null) return out;
        JSONObject rendererText = column.optJSONObject("musicResponsiveListItemFlexColumnRenderer");
        if (rendererText == null) return out;
        JSONObject text = rendererText.optJSONObject("text");
        if (text == null) return out;
        JSONArray runs = text.optJSONArray("runs");
        if (runs == null) return out;
        for (int i = 0; i < runs.length(); i++) {
            JSONObject run = runs.optJSONObject(i);
            if (run != null) out.add(run.optString("text", "").trim());
        }
        return out;
    }

    /** Первый watchEndpoint.videoId внутри объекта (overlay, flexColumns, navigation). */
    static String watchVideoId(Object node) {
        if (node == null) return "";
        if (node instanceof JSONObject) {
            JSONObject object = (JSONObject) node;
            JSONObject endpoint = object.optJSONObject("watchEndpoint");
            if (endpoint != null) {
                String id = endpoint.optString("videoId", "");
                if (!id.isEmpty()) return id;
            }
            Iterator<String> names = object.keys();
            while (names.hasNext()) {
                String found = watchVideoId(object.opt(names.next()));
                if (!found.isEmpty()) return found;
            }
        } else if (node instanceof JSONArray) {
            JSONArray array = (JSONArray) node;
            for (int i = 0; i < array.length(); i++) {
                String found = watchVideoId(array.opt(i));
                if (!found.isEmpty()) return found;
            }
        }
        return "";
    }

    /** Длительность "3:45" / "1:03:45" в миллисекундах или 0. */
    static long durationMs(String text) {
        if (text == null) return 0L;
        String[] parts = text.trim().split(":");
        if (parts.length < 2 || parts.length > 3) return 0L;
        long total = 0L;
        for (String part : parts) {
            try {
                total = total * 60L + Long.parseLong(part.trim());
            } catch (NumberFormatException e) {
                return 0L;
            }
        }
        return total * 1000L;
    }

    /** Похоже ли на длительность mm:ss / h:mm:ss. */
    static boolean isDuration(String text) {
        if (text == null) return false;
        return text.trim().matches("\\d{1,2}:\\d{2}(:\\d{2})?");
    }
}
