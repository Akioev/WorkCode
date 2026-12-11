package com.example.workcode;

import android.widget.SeekBar;

/** Перемотка: пока палец на полосе, позицию не перезаписываем. */
final class SeekHandler implements SeekBar.OnSeekBarChangeListener {

    interface OnSeek {
        void onSeek(int ms);
    }

    private final OnSeek onSeek;
    private boolean dragging;

    SeekHandler(OnSeek onSeek) {
        this.onSeek = onSeek;
    }

    boolean dragging() {
        return dragging;
    }

    @Override
    public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
    }

    @Override
    public void onStartTrackingTouch(SeekBar seekBar) {
        dragging = true;
    }

    @Override
    public void onStopTrackingTouch(SeekBar seekBar) {
        onSeek.onSeek(seekBar.getProgress());
        dragging = false;
    }
}
