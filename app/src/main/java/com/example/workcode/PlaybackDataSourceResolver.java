package com.example.workcode;

import android.content.Context;
import android.net.Uri;

import androidx.annotation.Nullable;
import androidx.media3.datasource.DataSpec;
import androidx.media3.datasource.ResolvingDataSource;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

/**
 * Единая точка маршрутизации источника: ytmusic:// разрешается в прямой аудиопоток
 * с его User-Agent, VK-домены получают UA сессии VK, остальные — мобильный Chrome.
 */
final class PlaybackDataSourceResolver implements ResolvingDataSource.Resolver {

    /** Стандартный мобильный UA для обычных ссылок. */
    static final String DEFAULT_UA =
            "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 "
                    + "(KHTML, like Gecko) Chrome/134.0.0.0 Mobile Safari/537.36";

    /** Схема виртуальных треков YouTube Music. */
    static final String SCHEME = "ytmusic";

    private final VkAuthStore vkAuth;
    private final YtAuthStore ytAuth;

    PlaybackDataSourceResolver(Context context) {
        vkAuth = new VkAuthStore(context);
        ytAuth = new YtAuthStore(context);
    }

    @Override
    public DataSpec resolveDataSpec(DataSpec dataSpec) throws IOException {
        Uri uri = dataSpec.uri;
        String scheme = uri.getScheme() == null ? "" : uri.getScheme();
        String host = uri.getHost() == null ? "" : uri.getHost();

        if (SCHEME.equals(scheme)) {
            return resolveYt(dataSpec, uri);
        }
        if (isVkHost(host)) {
            return withUserAgent(dataSpec, vkAuth.userAgent());
        }
        return withUserAgent(dataSpec, DEFAULT_UA);
    }

    /** ytmusic://videoId → googlevideo с UA, которым запросили поток. */
    private DataSpec resolveYt(DataSpec dataSpec, Uri uri) throws IOException {
        String videoId = videoIdOf(uri);
        if (videoId.isEmpty()) {
            throw new IOException("YT: не удалось определить videoId");
        }
        YtResolvedStream stream;
        try {
            stream = new YtMusicProvider(ytAuth).resolveStreamSync(videoId);
        } catch (IOException e) {
            throw e;
        } catch (Exception e) {
            throw new IOException("YT: " + (e.getMessage() == null
                    ? "не удалось получить поток" : e.getMessage()));
        }
        if (stream == null || !stream.isValid()) {
            throw new IOException("YT: пустой аудиопоток");
        }
        androidx.media3.datasource.DataSpec resolved = dataSpec.buildUpon()
                .setUri(Uri.parse(stream.url))
                .build();
        if (stream.isHls) {
            // HLS-манифест: плеер обязан открыть его как HLS, а не как mp4.
            resolved = resolved.buildUpon()
                    .setKey(resolved.key + "#hls")
                    .build();
        }
        return withUserAgent(resolved, stream.userAgent);
    }

    /** videoId из ytmusic://host или ytmusic:////host (schemeSpecificPart). */
    static String videoIdOf(Uri uri) {
        String host = uri.getHost();
        if (host != null && !host.isEmpty()) return host;
        String part = uri.getSchemeSpecificPart();
        if (part == null) return "";
        String id = part.replace("//", "");
        while (id.startsWith("/")) id = id.substring(1);
        int slash = id.indexOf('/');
        return slash >= 0 ? id.substring(0, slash) : id;
    }

    private static boolean isVkHost(String host) {
        if (host == null) return false;
        return host.contains("vk.com") || host.contains("vkuseraudio")
                || host.contains("mycdn") || host.contains("userapi");
    }

    /** Копия DataSpec с нужным User-Agent (остальные заголовки сохраняются). */
    static DataSpec withUserAgent(DataSpec dataSpec, @Nullable String userAgent) {
        Map<String, String> headers = new HashMap<>(dataSpec.httpRequestHeaders);
        if (userAgent != null && !userAgent.isEmpty()) headers.put("User-Agent", userAgent);
        return dataSpec.buildUpon().setHttpRequestHeaders(headers).build();
    }
}
