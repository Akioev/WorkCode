package com.example.workcode;

import android.graphics.Bitmap;

/** Готовая обложка (может быть null). Отдельный файл: без вложенных классов. */
interface ImageDone {
    void onImage(Bitmap bitmap);
}
