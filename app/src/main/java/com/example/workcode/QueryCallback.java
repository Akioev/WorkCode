package com.example.workcode;

/** Колбэк изменения строки поиска. Отдельный файл: без вложенных классов. */
interface QueryCallback {
    void onQuery(String query);
}
