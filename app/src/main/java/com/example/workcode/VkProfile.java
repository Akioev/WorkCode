package com.example.workcode;

/** Профиль VK: имя, аватар и числовой ID. */
final class VkProfile {

    final String userId;
    final String name;
    final String avatarUrl;

    VkProfile(String userId, String name, String avatarUrl) {
        this.userId = userId;
        this.name = name;
        this.avatarUrl = avatarUrl == null ? "" : avatarUrl;
    }
}
