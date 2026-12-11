package com.example.workcode;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

/** Вызывает действие, когда пользователь докрутил почти до конца списка. */
final class EndlessScroll extends RecyclerView.OnScrollListener {

    interface OnEnd {
        void onEnd();
    }

    /** Сколько элементов остаётся до конца списка, чтобы начать догрузку. */
    private static final int THRESHOLD = 4;

    private final LinearLayoutManager layoutManager;
    private final OnEnd onEnd;

    EndlessScroll(LinearLayoutManager layoutManager, OnEnd onEnd) {
        this.layoutManager = layoutManager;
        this.onEnd = onEnd;
    }

    @Override
    public void onScrolled(@NonNull RecyclerView recyclerView, int dx, int dy) {
        super.onScrolled(recyclerView, dx, dy);
        if (dy <= 0) return;
        int lastVisible = layoutManager.findLastVisibleItemPosition();
        int total = layoutManager.getItemCount();
        if (total > 0 && lastVisible >= total - THRESHOLD) {
            onEnd.onEnd();
        }
    }
}
