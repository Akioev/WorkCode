package com.example.workcode;

import android.widget.SeekBar;

/** Перемотка в полноэкранном плеере: пока тянут, прогресс не перезаписывается. */
final class PlayerSeekListener implements SeekBar.OnSeekBarChangeListener {

    private final PlayerScreenFragment fragment;

    PlayerSeekListener(PlayerScreenFragment fragment) {
        this.fragment = fragment;
    }

    @Override
    public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
        // Применяем на отпускании, чтобы не дёргать плеер на каждый пиксель.
    }

    @Override
    public void onStartTrackingTouch(SeekBar seekBar) {
        fragment.setSeeking(true);
    }

    @Override
    public void onStopTrackingTouch(SeekBar seekBar) {
        fragment.seekTo(seekBar.getProgress());
        fragment.setSeeking(false);
    }
}
