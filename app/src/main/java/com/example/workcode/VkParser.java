package com.example.workcode;

import org.json.JSONObject;

/** Разбор успешного ответа VK API в модель (треки, плейлисты, профиль). */
interface VkParser<T> {
    T parse(JSONObject json);
}
