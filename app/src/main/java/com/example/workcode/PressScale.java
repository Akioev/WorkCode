package com.example.workcode;

import android.view.MotionEvent;
import android.view.View;

/** Лёгкое сжатие кнопки при нажатии и возврат к обычному масштабу. */
final class PressScale implements View.OnTouchListener {

    private static final float PRESSED = 0.92f;
    private static final long DOWN_MS = 100L;
    private static final long UP_MS = 120L;

    @Override
    public boolean onTouch(View v, MotionEvent event) {
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                v.animate().scaleX(PRESSED).scaleY(PRESSED)
                        .setDuration(DOWN_MS).start();
                break;
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                v.animate().scaleX(1f).scaleY(1f)
                        .setDuration(UP_MS).start();
                break;
            default:
                break;
        }
        // Не перехватываем клик: обработчику остаётся обычный OnClickListener.
        return false;
    }

    /** Навешивает отклик нажатия на кнопки. */
    static void attach(View... views) {
        PressScale press = new PressScale();
        for (View view : views) {
            if (view != null) view.setOnTouchListener(press);
        }
    }
}
