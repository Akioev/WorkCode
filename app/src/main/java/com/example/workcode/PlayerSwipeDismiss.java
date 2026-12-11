package com.example.workcode;

import android.view.MotionEvent;
import android.view.VelocityTracker;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.animation.AccelerateInterpolator;
import android.view.animation.DecelerateInterpolator;

/**
 * Свайп экрана плеера сверху вниз: view следует за пальцем, а при достаточном
 * смещении или скорости плавно уезжает за нижний край и закрывается.
 */
final class PlayerSwipeDismiss implements View.OnTouchListener {

    interface OnDismiss {
        void onDismiss();
    }

    /** Доля высоты экрана, после которой свайп считается закрывающим. */
    private static final float CLOSE_FRACTION = 0.27f;
    private static final float FLING_VELOCITY = 900f;

    private final View target;
    private final OnDismiss onDismiss;
    private final int touchSlop;

    private VelocityTracker tracker;
    private float downY;
    private float downX;
    private boolean dragging;

    PlayerSwipeDismiss(View target, OnDismiss onDismiss) {
        this.target = target;
        this.onDismiss = onDismiss;
        this.touchSlop = ViewConfiguration.get(target.getContext()).getScaledTouchSlop();
    }

    @Override
    public boolean onTouch(View v, MotionEvent event) {
        if (tracker == null) tracker = VelocityTracker.obtain();
        tracker.addMovement(event);

        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                downY = event.getRawY();
                downX = event.getRawX();
                dragging = false;
                return true;
            case MotionEvent.ACTION_MOVE: {
                float dy = event.getRawY() - downY;
                float dx = event.getRawX() - downX;
                if (!dragging && dy > touchSlop && dy > Math.abs(dx)) {
                    dragging = true;
                    // Пока тянем вниз, вложенные прокрутки не должны перехватывать жест.
                    v.getParent().requestDisallowInterceptTouchEvent(true);
                }
                if (dragging) {
                    target.setTranslationY(Math.max(0f, dy));
                }
                return true;
            }
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL: {
                tracker.computeCurrentVelocity(1000);
                float velocity = tracker.getYVelocity();
                boolean close = dragging && (target.getTranslationY() >
                        target.getHeight() * CLOSE_FRACTION || velocity > FLING_VELOCITY);
                dragging = false;
                tracker.recycle();
                tracker = null;
                if (close) animateOut();
                else animateBack();
                return true;
            }
            default:
                return false;
        }
    }

    private void animateOut() {
        target.animate().translationY(target.getHeight())
                .setDuration(220)
                .setInterpolator(new AccelerateInterpolator())
                .withEndAction(onDismiss::onDismiss)
                .start();
    }

    private void animateBack() {
        target.animate().translationY(0f)
                .setDuration(220)
                .setInterpolator(new DecelerateInterpolator())
                .start();
    }
}
