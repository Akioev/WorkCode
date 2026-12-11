package com.example.workcode;

/** Разрешённый аудиопоток YouTube: URL, User-Agent запроса и признак HLS-манифеста. */
final class YtResolvedStream {

    final String url;
    final String userAgent;
    /** true, если url — HLS-манифест (.m3u8): плеер должен открыть его как HLS. */
    final boolean isHls;

    YtResolvedStream(String url, String userAgent) {
        this(url, userAgent, false);
    }

    YtResolvedStream(String url, String userAgent, boolean isHls) {
        this.url = url == null ? "" : url;
        this.userAgent = userAgent == null ? "" : userAgent;
        this.isHls = isHls;
    }

    boolean isValid() {
        return url.startsWith("http");
    }
}
