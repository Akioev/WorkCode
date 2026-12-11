package com.example.workcode;

import android.widget.SeekBar;

/** Перемотка мини-плеера: пока тянут ползунок, прогресс не перезаписывается. */
final class MiniSeekListener implements SeekBar.OnSeekBarChangeListener {

    private final MainActivity activity;

    MiniSeekListener(MainActivity activity) {
        this.activity = activity;
    }

    @Override
    public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
        // Ничего: применяем на отпускании.
    }

    @Override
    public void onStartTrackingTouch(SeekBar seekBar) {
        activity.setMiniDragging(true);
    }

    @Override
    public void onStopTrackingTouch(SeekBar seekBar) {
        activity.seekMini(seekBar.getProgress());
        activity.setMiniDragging(false);
    }
}
