package com.example.workcode;

/** Результат прямого входа в VK: токен, 2FA, капча или ошибка. */
final class VkAuthResult {

    final String accessToken;
    final String userId;
    final String userAgent;

    final boolean need2fa;
    final String validationType;
    final String validationSid;
    final String phoneMask;
    final String redirectUri;

    final boolean needCaptcha;
    final String captchaSid;
    final String captchaImg;

    final String error;

    private VkAuthResult(String accessToken, String userId, String userAgent,
                         boolean need2fa, String validationType, String validationSid,
                         String phoneMask, String redirectUri,
                         boolean needCaptcha, String captchaSid, String captchaImg,
                         String error) {
        this.accessToken = accessToken == null ? "" : accessToken;
        this.userId = userId == null ? "" : userId;
        this.userAgent = userAgent == null ? "" : userAgent;
        this.need2fa = need2fa;
        this.validationType = validationType == null ? "" : validationType;
        this.validationSid = validationSid == null ? "" : validationSid;
        this.phoneMask = phoneMask == null ? "" : phoneMask;
        this.redirectUri = redirectUri == null ? "" : redirectUri;
        this.needCaptcha = needCaptcha;
        this.captchaSid = captchaSid == null ? "" : captchaSid;
        this.captchaImg = captchaImg == null ? "" : captchaImg;
        this.error = error == null ? "" : error;
    }

    static VkAuthResult success(String token, String userId, String userAgent) {
        return new VkAuthResult(token, userId, userAgent,
                false, "", "", "", "", false, "", "", "");
    }

    static VkAuthResult twoFactor(String userAgent, String validationType, String validationSid,
                                  String phoneMask, String redirectUri) {
        return new VkAuthResult("", "", userAgent,
                true, validationType, validationSid, phoneMask, redirectUri,
                false, "", "", "");
    }

    static VkAuthResult captcha(String userAgent, String captchaSid, String captchaImg) {
        return new VkAuthResult("", "", userAgent,
                false, "", "", "", "",
                true, captchaSid, captchaImg, "");
    }

    static VkAuthResult error(String message) {
        return new VkAuthResult("", "", "",
                false, "", "", "", "", false, "", "", message);
    }

    boolean isSuccess() {
        return !accessToken.isEmpty();
    }
}
