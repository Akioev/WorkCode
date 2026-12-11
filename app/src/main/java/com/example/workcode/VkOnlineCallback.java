package com.example.workcode;

import java.util.List;

/**
 * Страницы VK в «Онлайн»: добавляет треки к списку, догружает следующую порцию
 * при прокрутке и показывает ошибки VK.
 */
final class VkOnlineCallback implements VkCallback<List<Track>> {

    private final OnlineFragment owner;
    private final int mode;
    private final int offset;
    private final int count;

    VkOnlineCallback(OnlineFragment owner, int mode, int offset, int count) {
        this.owner = owner;
        this.mode = mode;
        this.offset = offset;
        this.count = count;
    }

    @Override
    public void onSuccess(List<Track> result) {
        owner.onVkPage(mode, offset, count, result);
    }

    @Override
    public void onError(String message) {
        owner.onVkError(mode, offset, message);
    }
}
