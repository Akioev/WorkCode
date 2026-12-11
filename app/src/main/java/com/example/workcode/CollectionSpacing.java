package com.example.workcode;

import android.graphics.Rect;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

/** Отступы сетки «Коллекции»: равные зазоры между карточками и полные строки без отступа. */
final class CollectionSpacing extends RecyclerView.ItemDecoration {

    private final int gap;
    private final int rowGap;

    CollectionSpacing(int gap, int rowGap) {
        this.gap = gap;
        this.rowGap = rowGap;
    }

    @Override
    public void getItemOffsets(@NonNull Rect outRect, @NonNull View view,
                               @NonNull RecyclerView parent, @NonNull RecyclerView.State state) {
        int position = parent.getChildAdapterPosition(view);
        if (position == RecyclerView.NO_POSITION) return;
        RecyclerView.Adapter<?> adapter = parent.getAdapter();
        if (!(adapter instanceof CollectionAdapter)) return;

        CollectionAdapter collection = (CollectionAdapter) adapter;
        if (collection.isFullWidth(position)) {
            // Заголовки и строки треков: на всю ширину, без бокового отступа.
            outRect.set(0, rowGap, 0, 0);
            return;
        }
        int spanIndex = collection.spanIndex(position);
        // padding сетки 14dp + gap/2 = ровно 16dp от края экрана до карточки,
        // между колонками ровно gap (14dp).
        outRect.set(spanIndex == 0 ? gap / 2 : 0, rowGap,
                spanIndex == 0 ? 0 : gap / 2, 0);
    }
}
