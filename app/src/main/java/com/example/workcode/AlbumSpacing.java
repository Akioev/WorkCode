package com.example.workcode;

import android.graphics.Rect;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

/** Отступы сетки альбомов: зазор между колонками и рядами, внешние поля из padding списка. */
final class AlbumSpacing extends RecyclerView.ItemDecoration {

    private final int gap;
    private final int rowGap;

    AlbumSpacing(int gap, int rowGap) {
        this.gap = gap;
        this.rowGap = rowGap;
    }

    @Override
    public void getItemOffsets(@NonNull Rect outRect, @NonNull View view,
                               @NonNull RecyclerView parent, @NonNull RecyclerView.State state) {
        int position = parent.getChildAdapterPosition(view);
        if (position == RecyclerView.NO_POSITION) return;
        boolean left = position % 2 == 0;
        outRect.set(left ? 0 : gap / 2, rowGap,
                left ? gap / 2 : 0, 0);
    }
}
