package com.example.workcode;

/** Плитка быстрого доступа на «Главной»: иконка/обложка и подпись. */
final class HomeTile {

    static final int ACTION_FAVORITES = 0;
    static final int ACTION_WAVE = 1;
    static final int ACTION_PLAYLIST = 2;

    final int action;
    final String title;
    final int iconRes;
    final int iconTint;
    final int boxColor;
    final Track art;
    final String playlist;

    HomeTile(int action, String title, int iconRes, int iconTint, int boxColor,
             Track art, String playlist) {
        this.action = action;
        this.title = title;
        this.iconRes = iconRes;
        this.iconTint = iconTint;
        this.boxColor = boxColor;
        this.art = art;
        this.playlist = playlist;
    }
}
