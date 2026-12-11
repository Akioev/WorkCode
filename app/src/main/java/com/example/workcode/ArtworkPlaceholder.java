package com.example.workcode;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;

import java.io.ByteArrayOutputStream;

/**
 * Тёмная PNG-заглушка обложки для системного уведомления: фон #242426
 * и фирменная 5-полосная волна по центру, чтобы не дублировать бейдж приложения.
 */
final class ArtworkPlaceholder {

    private static final int SIZE = 256;
    /** Высота волны: ~40% ширины, крайние полосы не достают до бейджа. */
    private static final float WAVE_HEIGHT = SIZE * 0.4f;
    /** Высоты 5 полос относительно максимума (как в иконке вкладки). */
    private static final float[] BARS = {0.36f, 0.72f, 0.5f, 1f, 0.36f};

    private static volatile byte[] cached;

    private ArtworkPlaceholder() {
    }

    /** Сжатый PNG 256x256 с волной; кэшируется на весь процесс. */
    static byte[] png() {
        byte[] local = cached;
        if (local != null) return local;

        Bitmap bitmap = Bitmap.createBitmap(SIZE, SIZE, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);
        canvas.drawColor(Color.parseColor("#242426"));

        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        paint.setColor(Color.parseColor("#78787D"));
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeCap(Paint.Cap.ROUND);
        paint.setStrokeWidth(SIZE * 0.035f);

        float centerX = SIZE / 2f;
        float centerY = SIZE / 2f;
        float step = WAVE_HEIGHT / 6f;
        for (int i = 0; i < BARS.length; i++) {
            float x = centerX + (i - 2) * step;
            float half = WAVE_HEIGHT * BARS[i] / 2f;
            canvas.drawLine(x, centerY - half, x, centerY + half, paint);
        }

        ByteArrayOutputStream out = new ByteArrayOutputStream();
        bitmap.compress(Bitmap.CompressFormat.PNG, 100, out);
        bitmap.recycle();
        local = out.toByteArray();
        cached = local;
        return local;
    }
}
