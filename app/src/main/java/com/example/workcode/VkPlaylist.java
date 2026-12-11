package com.example.workcode;

/** Плейлист VK Музыки. */
final class VkPlaylist {

    final String ownerId;
    final String playlistId;
    final String accessKey;
    final String title;
    final int count;
    final String coverUrl;

    VkPlaylist(String ownerId, String playlistId, String accessKey, String title,
               int count, String coverUrl) {
        this.ownerId = ownerId;
        this.playlistId = playlistId;
        this.accessKey = accessKey == null ? "" : accessKey;
        this.title = title == null || title.isEmpty() ? "Плейлист" : title;
        this.count = count;
        this.coverUrl = coverUrl == null ? "" : coverUrl;
    }
}
