package com.example.workcode;

import androidx.recyclerview.widget.GridLayoutManager;

/** Раскладка сетки «Коллекции»: заголовки и треки на всю ширину, карточки по одной колонке. */
final class CollectionSpanLookup extends GridLayoutManager.SpanSizeLookup {

    private final CollectionAdapter adapter;

    CollectionSpanLookup(CollectionAdapter adapter) {
        this.adapter = adapter;
    }

    @Override
    public int getSpanSize(int position) {
        return adapter.isFullWidth(position) ? 2 : 1;
    }
}
