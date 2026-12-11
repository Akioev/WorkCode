package com.example.workcode;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import android.util.AttributeSet;
import android.view.View;
import android.view.animation.AccelerateDecelerateInterpolator;

/**
 * Пульсирующая сфера «Моей волны»: мягкое жёлтое свечение и три полупрозрачных
 * кольца. Пульсация идёт только когда поток играет.
 */
public final class WaveOrbView extends View {

    private static final int ACCENT_R = 255;
    private static final int ACCENT_G = 213;
    private static final int ACCENT_B = 79;
    private static final long PULSE_MS = 2400L;

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private float phase;
    private ValueAnimator animator;

    public WaveOrbView(Context context) {
        super(context);
    }

    public WaveOrbView(Context context, AttributeSet attrs) {
        super(context, attrs);
    }

    /** Запускает циклическую пульсацию (если ещё не запущена). */
    void startPulse() {
        if (animator == null) {
            animator = ValueAnimator.ofFloat(0f, 1f);
            animator.setDuration(PULSE_MS);
            animator.setRepeatCount(ValueAnimator.INFINITE);
            animator.setRepeatMode(ValueAnimator.REVERSE);
            animator.setInterpolator(new AccelerateDecelerateInterpolator());
            animator.addUpdateListener(animation -> {
                phase = (float) animation.getAnimatedValue();
                invalidate();
            });
        }
        if (!animator.isStarted()) animator.start();
    }

    /** Плавно останавливает пульсацию и возвращает сферу в спокойное состояние. */
    void stopPulse() {
        if (animator != null) {
            animator.cancel();
            animator = null;
        }
        if (phase != 0f) {
            phase = 0f;
            invalidate();
        }
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float cx = getWidth() / 2f;
        float cy = getHeight() / 2f;
        float base = Math.min(getWidth(), getHeight()) / 2f;
        if (base <= 0f) return;

        // Мягкое радиальное свечение.
        int glowAlpha = (int) (34 + 26 * phase);
        paint.setStyle(Paint.Style.FILL);
        paint.setShader(new RadialGradient(cx, cy, base * 0.95f,
                new int[]{
                        Color.argb(glowAlpha, ACCENT_R, ACCENT_G, ACCENT_B),
                        Color.argb((int) (glowAlpha * 0.45f), ACCENT_R, ACCENT_G, ACCENT_B),
                        Color.TRANSPARENT
                },
                new float[]{0f, 0.45f, 1f}, Shader.TileMode.CLAMP));
        canvas.drawCircle(cx, cy, base * 0.95f, paint);
        paint.setShader(null);

        // Три концентрических кольца тёплого жёлтого цвета.
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(dp(1.2f));
        for (int i = 0; i < 3; i++) {
            float radius = base * (0.34f + 0.18f * i) * (1f + 0.06f * phase)
                    + base * 0.05f * phase * (i + 1);
            int alpha = (int) ((26 - i * 6) + 6 * phase * (i % 2 == 0 ? 1 : -1));
            alpha = Math.max(10, Math.min(64, alpha));
            paint.setColor(Color.argb(alpha, ACCENT_R, ACCENT_G, ACCENT_B));
            canvas.drawCircle(cx, cy, radius, paint);
        }
    }

    private float dp(float value) {
        return getResources().getDisplayMetrics().density * value;
    }
}
