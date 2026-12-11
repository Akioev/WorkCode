package com.example.workcode;

import android.content.Context;

/**
 * Приоритет онлайн-источников: YouTube Music → VK Музыка → каталог Internet Archive.
 * Выбор живёт в настройках, экраны только спрашивают текущий источник.
 */
final class OnlineSources {

    static final int YOUTUBE = 0;
    static final int VK = 1;
    static final int ARCHIVE = 2;

    private OnlineSources() {
    }

    static int current(Context context) {
        if (new YtAuthStore(context).isEnabled()) return YOUTUBE;
        if (new VkAuthStore(context).isConnected()) return VK;
        return ARCHIVE;
    }
}
