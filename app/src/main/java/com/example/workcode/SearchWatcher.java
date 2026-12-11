package com.example.workcode;

import android.text.Editable;
import android.text.TextWatcher;

/** Наблюдатель за полем поиска. Отдельный класс: без анонимных классов. */
final class SearchWatcher implements TextWatcher {

    private final QueryCallback callback;

    SearchWatcher(QueryCallback callback) {
        this.callback = callback;
    }

    @Override
    public void beforeTextChanged(CharSequence s, int start, int count, int after) {
    }

    @Override
    public void onTextChanged(CharSequence s, int start, int before, int count) {
    }

    @Override
    public void afterTextChanged(Editable s) {
        callback.onQuery(s.toString());
    }
}
