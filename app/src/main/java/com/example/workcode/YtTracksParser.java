package com.example.workcode;

import org.json.JSONObject;

import java.util.List;

/** Разбор ответа InnerTube в список треков (отдельный файл: без вложенных интерфейсов). */
interface YtTracksParser {
    List<Track> parse(JSONObject root);
}
