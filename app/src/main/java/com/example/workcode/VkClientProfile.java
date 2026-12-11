package com.example.workcode;

/** Клиентские профили для прямого входа в VK: Kate Mobile и официальный Android. */
final class VkClientProfile {

    static final VkClientProfile KATE = new VkClientProfile("Kate Mobile", "2685278",
            "lxhD8OD7dMsqtXIm5IUY",
            "KateMobileAndroid/56 lite-460 (Android 4.4.2; SDK 19; x86; "
                    + "unknown Android SDK built for x86; en)");

    static final VkClientProfile VK_ANDROID = new VkClientProfile("VK Android", "2274003",
            "hHbZxrka2uZ6jB1inYsH",
            "VKAndroidApp/5.52-4543 (Android 5.1.1; SDK 22; x86; "
                    + "unknown Android SDK built for x86; en; 320x240)");

    private final String label;
    private final String clientId;
    private final String clientSecret;
    private final String userAgent;

    private VkClientProfile(String label, String clientId, String clientSecret,
                            String userAgent) {
        this.label = label;
        this.clientId = clientId;
        this.clientSecret = clientSecret;
        this.userAgent = userAgent;
    }

    String label() {
        return label;
    }

    String clientId() {
        return clientId;
    }

    String clientSecret() {
        return clientSecret;
    }

    String userAgent() {
        return userAgent;
    }
}
