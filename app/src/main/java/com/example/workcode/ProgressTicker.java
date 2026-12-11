package com.example.workcode;

import android.os.Handler;
import android.os.Looper;

/** Тикер обновления прогресса плеера раз в полсекунды (без анонимных классов). */
final class ProgressTicker implements Runnable {

    interface Tick {
        void onTick();
    }

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Tick tick;

    ProgressTicker(Tick tick) {
        this.tick = tick;
    }

    void start() {
        handler.post(this);
    }

    void stop() {
        handler.removeCallbacks(this);
    }

    @Override
    public void run() {
        tick.onTick();
        handler.postDelayed(this, 500);
    }
}
