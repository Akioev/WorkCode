package com.example.workcode;

import java.util.List;

/** Список плейлистов VK для сетки «Онлайн». */
final class VkPlaylistsResult implements VkCallback<List<VkPlaylist>> {

    private final OnlineFragment owner;

    VkPlaylistsResult(OnlineFragment owner) {
        this.owner = owner;
    }

    @Override
    public void onSuccess(List<VkPlaylist> result) {
        owner.onVkPlaylists(result);
    }

    @Override
    public void onError(String message) {
        owner.onVkPlaylistsError(message);
    }
}
