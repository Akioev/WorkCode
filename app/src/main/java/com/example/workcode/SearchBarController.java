package com.example.workcode;

import android.view.View;
import android.widget.ImageButton;

/** Общая логика строки поиска: крестик очистки виден только при введённом тексте. */
final class SearchBarController {

    interface OnClear {
        void onClear();
    }

    private final ImageButton clear;

    SearchBarController(View root, OnClear onClear) {        clear = root.findViewById(R.id.searchClear);
        clear.setOnClickListener(v -> onClear.onClear());
        android.widget.EditText input = root.findViewById(R.id.searchInput);
        input.addTextChangedListener(new SearchWatcher(text ->
                clear.setVisibility(text == null || text.isEmpty() ? View.GONE : View.VISIBLE)));
        clear.setVisibility(View.GONE);
    }
}
