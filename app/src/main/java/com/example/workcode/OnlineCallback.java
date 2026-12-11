package com.example.workcode;

import android.view.View;
import android.widget.TextView;

import java.util.List;
import java.util.Set;

/**
 * Колбэк онлайн-каталога: добавляет страницу к списку и помнит, какую грузить дальше.
 * Отдельный класс, без анонимных.
 */
final class OnlineCallback implements OnlineResult {

    private final List<Track> tracks;
    private final TrackAdapter adapter;
    private final View empty;
    private final TextView emptyText;
    private final TextView toast;
    private final Prefs prefs;
    private final OnlineProvider provider;
    private final String query;
    private final Set<String> seen;
    private final View loadingView;
    private final View loadingMoreView;

    private int page = 1;
    private boolean loading;
    private boolean exhausted;

    OnlineCallback(List<Track> tracks, TrackAdapter adapter, View empty, TextView emptyText,
                   TextView toast, Prefs prefs, OnlineProvider provider, String query,
                   Set<String> seen, View loading, View loadingMore) {
        this.tracks = tracks;
        this.adapter = adapter;
        this.empty = empty;
        this.emptyText = emptyText;
        this.toast = toast;
        this.prefs = prefs;
        this.provider = provider;
        this.query = query;
        this.seen = seen;
        this.loadingView = loading;
        this.loadingMoreView = loadingMore;
    }

    /** Новая поисковая выдача: сбрасываем страницы. */
    void restart() {
        page = 1;
        exhausted = false;
        loading = false;
    }

    /** Догрузка следующей страницы, если ещё есть что и не идёт загрузка. */
    void loadMore() {
        if (loading || exhausted) return;
        loading = true;
        page++;
        showLoadingHint();
        if (loadingMoreView != null) loadingMoreView.setVisibility(View.VISIBLE);
        provider.fetchPage(query, page, seen, this);
    }

    /**
     * Подсказка «Загрузка…» внизу экрана. Показывается только первые два раза,
     * чтобы потом не мешать.
     */
    private void showLoadingHint() {
        if (toast == null || prefs == null) return;
        if (prefs.loadingHintShown() >= 2) return;
        prefs.incrementLoadingHint();
        toast.setVisibility(View.VISIBLE);
        toast.postDelayed(() -> toast.setVisibility(View.GONE), 1400);
    }

    @Override
    public void onResult(List<Track> result) {
        loading = false;
        if (loadingView != null) loadingView.setVisibility(View.GONE);
        if (loadingMoreView != null) loadingMoreView.setVisibility(View.GONE);
        if (result.isEmpty()) {
            exhausted = true;
            if (tracks.isEmpty()) showEmpty("Больше ничего нет");
            return;
        }
        tracks.addAll(result);
        adapter.notifyDataSetChanged();
        if (empty != null) empty.setVisibility(View.GONE);
    }

    @Override
    public void onError(String message) {
        loading = false;
        if (loadingView != null) loadingView.setVisibility(View.GONE);
        if (loadingMoreView != null) loadingMoreView.setVisibility(View.GONE);
        if (tracks.isEmpty()) showEmpty(message);
        else if (toast != null) {
            toast.setText(message);
            toast.setVisibility(View.VISIBLE);
            toast.postDelayed(() -> toast.setVisibility(View.GONE), 1800);
        }
    }

    private void showEmpty(String message) {
        if (empty == null) return;
        empty.setVisibility(View.VISIBLE);
        if (emptyText != null) emptyText.setText(message);
    }
}
