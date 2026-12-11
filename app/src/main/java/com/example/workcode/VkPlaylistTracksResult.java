package com.example.workcode;

import java.util.List;

/** Треки выбранного плейлиста VK: открываются в режиме просмотра PlaylistFragment. */
final class VkPlaylistTracksResult implements VkCallback<List<Track>> {

    private final OnlineFragment owner;
    private final VkPlaylist playlist;

    VkPlaylistTracksResult(OnlineFragment owner, VkPlaylist playlist) {
        this.owner = owner;
        this.playlist = playlist;
    }

    @Override
    public void onSuccess(List<Track> result) {
        owner.openVkPlaylist(playlist, result);
    }

    @Override
    public void onError(String message) {
        owner.showMessage(message);
    }
}
