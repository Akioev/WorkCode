package com.example.workcode;

import android.os.Handler;
import android.os.Looper;

import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.GZIPInputStream;

/**
 * YouTube Music через InnerTube (api/v1): поиск, чарты, радио, библиотека и
 * разрешение аудиопотока. Чистый HttpURLConnection + org.json, без сторонних библиотек.
 * Запросы идут в фоновом потоке, колбэки возвращаются в главном.
 */
final class YtMusicProvider {

    private static final String MUSIC_API = "https://music.youtube.com/youtubei/v1/";
    private static final String YT_API = "https://www.youtube.com/youtubei/v1/";
    private static final String MUSIC_ORIGIN = "https://music.youtube.com";
    private static final String WEB_UA =
            "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 "
                    + "(KHTML, like Gecko) Chrome/134.0.0.0 Safari/537.36";
    private static final String ANDROID_VR_UA =
            "com.google.android.apps.youtube.vr.oculus/1.65.10 (Linux; U; Android 12L; "
                    + "eureka-user Build/SQ3A.220605.009.A1) gzip";
    private static final String IOS_UA =
            "com.google.ios.youtube/20.10.4 (iPhone16,2; U; CPU iOS 18_3_2 like Mac OS X)";

    /** Base64 параметров поиска песен (без %-экранирования). */
    private static final String SEARCH_PARAMS = "EgWKAQIIAWoKEAkQBRAKEAMQBA==";
    /** Техническая кука согласия: без неё музыка отдаёт экран consent. */
    private static final String CONSENT_COOKIE =
            "SOCS=CAESEwgDEgk0ODE3Nzk3MjQaAmVuIAEaBgiA_LyaBg";
    private static final String MUSIC_CLIENT_VERSION = "1.20250901.01.00";
    private static final String WEB_CLIENT_VERSION = "2.20250901.00.00";

    private final YtAuthStore store;
    private final Handler main = new Handler(Looper.getMainLooper());

    YtMusicProvider(YtAuthStore store) {
        this.store = store;
    }

    // --- поиск и подборки ---

    /** Поиск песен: при пустом ответе повтор без params, затем резервный www.youtube.com. */
    void searchSongs(String query, YtTrackCallback callback) {
        String q = query == null ? "" : query;
        JSONObject withParams = new JSONObject();
        JSONObject withoutParams = new JSONObject();
        try {
            withParams.put("context", musicContext());
            withParams.put("query", q);
            withParams.put("params", SEARCH_PARAMS);
            withoutParams.put("context", musicContext());
            withoutParams.put("query", q);
        } catch (Exception e) {
            fail(callback, "Не удалось собрать запрос");
            return;
        }
        new Thread(() -> {
            List<Track> tracks = new ArrayList<>();
            String error = "";
            try {
                tracks.addAll(publicTracks(MUSIC_API + "search?prettyPrint=false",
                        withParams.toString(), YtTrackParser::fromResponsiveList));
                if (tracks.isEmpty()) {
                    // params мог не подойти: повторяем обычный поиск.
                    tracks.addAll(publicTracks(MUSIC_API + "search?prettyPrint=false",
                            withoutParams.toString(), YtTrackParser::fromResponsiveList));
                }
            } catch (Exception e) {
                error = e.getMessage() == null ? "Нет связи с YouTube Music" : e.getMessage();
            }
            final List<Track> found = tracks;
            final String failure = error;
            if (!found.isEmpty()) {
                main.post(() -> callback.onTracks(found));
                return;
            }
            // Резервный каталог www.youtube.com: сработает при региональных блокировках.
            searchWeb(q + " music", callback);
        }, "yt-search").start();
    }

    /** Чарты music.youtube.com, иначе гарантированный поиск популярного. */
    void getPopularTracks(YtTrackCallback callback) {
        JSONObject body = new JSONObject();
        try {
            body.put("context", musicContext());
            body.put("browseId", "FEmusic_charts");
        } catch (Exception e) {
            fail(callback, "Не удалось собрать запрос");
            return;
        }
        new Thread(() -> {
            List<Track> tracks = new ArrayList<>();
            try {
                tracks.addAll(publicTracks(MUSIC_API + "browse?prettyPrint=false",
                        body.toString(), YtTrackParser::fromResponsiveList));
                if (tracks.isEmpty()) {
                    tracks.addAll(publicTracks(MUSIC_API + "browse?prettyPrint=false",
                            body.toString(), YtTrackParser::fromTwoRowItems));
                }
            } catch (Exception ignored) {
                // Чарты недоступны: ниже идёт поиск популярного.
            }
            final List<Track> charts = tracks;
            main.post(() -> {
                if (!charts.isEmpty()) {
                    callback.onTracks(charts);
                } else {
                    searchSongs("Top Music Hits 2026", callback);
                }
            });
        }, "yt-browse").start();
    }

    /** Радио вокруг трека: продолжение «Моей волны». */
    void getRadioTracks(String seedVideoId, YtTrackCallback callback) {
        JSONObject body = new JSONObject();
        try {
            body.put("context", musicContext());
            body.put("videoId", seedVideoId);
            body.put("playlistId", "RDAMVM" + seedVideoId);
        } catch (Exception e) {
            fail(callback, "Не удалось собрать запрос");
            return;
        }
        tracksPost("next", body, false, YtTrackParser::fromPlaylistPanel, callback);
    }

    /** Лайкнутые треки: единственный запрос с куками и SAPISIDHASH. */
    void getLikedTracks(YtTrackCallback callback) {
        if (!store.isSignedIn()) {
            fail(callback, "Войдите в Google-аккаунт");
            return;
        }
        JSONObject body = new JSONObject();
        try {
            body.put("context", musicContext());
            body.put("browseId", "FEmusic_liked_videos");
        } catch (Exception e) {
            fail(callback, "Не удалось собрать запрос");
            return;
        }
        tracksPost("browse", body, true, YtTrackParser::fromResponsiveList, callback);
    }

    // --- аудиопоток ---

    /** Кэш visitorData на сессию: без него YouTube часто отвечает 403. */
    private static String visitorDataCache = "";

    /** User-Agent клиента ANDROID_VR, под которым запрашиваются потоки. */
    static final String VR_UA =
            "com.google.android.apps.youtube.vr.oculus/1.61.48 (Linux; U; Android 12L; "
                    + "eureka-user Build/SQ3A.220605.009.A1)";

    /** visitorData из /youtubei/v1/visitor_id (один запрос за сессию). */
    synchronized String visitorData() {
        if (!visitorDataCache.isEmpty()) return visitorDataCache;
        try {
            JSONObject client = new JSONObject();
            client.put("clientName", "ANDROID_VR");
            client.put("clientVersion", "1.61.48");
            client.put("androidSdkVersion", 32);
            client.put("deviceMake", "Oculus");
            client.put("deviceModel", "Quest 3");
            client.put("osName", "Android");
            client.put("osVersion", "12L");
            client.put("hl", "en");
            client.put("gl", "US");
            JSONObject context = new JSONObject();
            context.put("client", client);
            JSONObject body = new JSONObject();
            body.put("context", context);

            Map<String, String> headers = new HashMap<>();
            headers.put("Content-Type", "application/json");
            headers.put("X-YouTube-Client-Name", "28");
            headers.put("X-YouTube-Client-Version", "1.61.48");
            String text = post(YT_API + "visitor_id?prettyPrint=false", body.toString(),
                    VR_UA, headers);
            JSONObject response = new JSONObject(text).optJSONObject("responseContext");
            String data = response == null ? "" : response.optString("visitorData", "");
            if (!data.isEmpty()) visitorDataCache = data;
        } catch (Exception ignored) {
            // Без visitorData пробуем клиентов без него.
        }
        return visitorDataCache;
    }

    /** Прямая ссылка на аудио для ytmusic://videoId (кэш после успешной проверки). */
    void resolveStreamUrl(String videoId, YtStreamCallback callback) {
        YtResolvedStream cached = YtStreamCache.get(videoId);
        if (cached != null) {
            main.post(() -> callback.onStream(cached));
            return;
        }
        new Thread(() -> {
            YtResolvedStream stream = null;
            String error = "";
            try {
                stream = resolveStreamSync(videoId);
            } catch (Exception e) {
                error = e.getMessage() == null ? "Нет связи с YouTube" : e.getMessage();
            }
            final YtResolvedStream result = stream;
            final String message = error;
            main.post(() -> {
                if (result != null) {
                    callback.onStream(result);
                } else {
                    callback.onError(message);
                }
            });
        }, "yt-stream").start();
    }

    /**
     * Подбор рабочего потока: ANDROID_VR → TVHTML5_SIMPLY_EMBEDDED → IOS (+HLS).
     * Ссылка кэшируется только после успешной проверки 200/206.
     */
    YtResolvedStream resolveStreamSync(String videoId) throws Exception {
        YtResolvedStream cached = YtStreamCache.get(videoId);
        if (cached != null) return cached;

        StringBuilder diag = new StringBuilder();
        String visitor = visitorData();

        // 1. ANDROID_VR.
        YtResolvedStream stream = tryClient(videoId, vrContext(visitor), VR_UA, "28",
                "1.61.48", "VR", diag);
        // 2. Встроенный клиент ТВ: часто отдаёт аудио без логина.
        if (stream == null) {
            stream = tryClient(videoId, tvContext(), PlaybackDataSourceResolver.DEFAULT_UA,
                    "85", "2.0", "TV", diag);
        }
        // 3. IOS, а при 403 на форматах — HLS-манифест.
        if (stream == null) {
            stream = tryClient(videoId, iosContext(), IOS_UA, "5", "20.10.4", "IOS", diag);
        }
        if (stream == null) {
            throw new java.io.IOException("YT: " + diag);
        }
        YtStreamCache.put(videoId, stream);
        return stream;
    }

    /**
     * Запрос player одним клиентом и проверка кандидатов probe-ом.
     * В diag пишется краткий итог: VR:403, TV:LOGIN_REQUIRED и т.п.
     */
    private YtResolvedStream tryClient(String videoId, JSONObject context, String userAgent,
                                       String clientName, String clientVersion, String label,
                                       StringBuilder diag) throws Exception {
        JSONObject root = player(videoId, context, userAgent, clientName, clientVersion);
        if (root == null) {
            diag.append(label).append(":нет ответа ");
            return null;
        }
        JSONObject playability = root.optJSONObject("playabilityStatus");
        String status = playability == null ? "" : playability.optString("status", "");
        if (!"OK".equals(status) && !status.isEmpty()) {
            diag.append(label).append(':').append(status).append(' ');
            return null;
        }

        JSONObject streaming = root.optJSONObject("streamingData");
        List<String> candidates = new ArrayList<>();
        if (streaming != null) {
            String mp4 = YtStreamParser.pickMime(streaming.optJSONArray("adaptiveFormats"),
                    "audio/mp4");
            if (!mp4.isEmpty()) candidates.add(mp4);
            String webm = YtStreamParser.pickMime(streaming.optJSONArray("adaptiveFormats"),
                    "audio/webm");
            if (!webm.isEmpty()) candidates.add(webm);
            String progressive = YtStreamParser.pickProgressive(
                    streaming.optJSONArray("formats"));
            if (!progressive.isEmpty()) candidates.add(progressive);
        }
        int lastCode = 0;
        for (String url : candidates) {
            int code = probeStream(url, userAgent);
            if (code == 200 || code == 206) return new YtResolvedStream(url, userAgent, false);
            lastCode = code;
        }

        // IOS: если прямые форматы не прошли, пробуем HLS-манифест.
        if ("IOS".equals(label) && streaming != null) {
            String hls = streaming.optString("hlsManifestUrl", "");
            if (!hls.isEmpty()) {
                int code = probeStream(hls, userAgent);
                if (code == 200) return new YtResolvedStream(hls, userAgent, true);
                lastCode = code;
            }
        }
        diag.append(label).append(candidates.isEmpty() ? ":нет-форматов" : ":" + lastCode)
                .append(' ');
        return null;
    }

    /** Ответ player или null при сетевой ошибке. Без куков пользователя. */
    private JSONObject player(String videoId, JSONObject context, String userAgent,
                              String clientName, String clientVersion) throws Exception {
        JSONObject body = new JSONObject();
        body.put("videoId", videoId);
        body.put("contentCheckOk", true);
        body.put("racyCheckOk", true);
        body.put("context", context);
        Map<String, String> headers = new HashMap<>();
        headers.put("Content-Type", "application/json");
        headers.put("Origin", "https://www.youtube.com");
        headers.put("X-YouTube-Client-Name", clientName);
        headers.put("X-YouTube-Client-Version", clientVersion);
        String visitor = visitorDataCache;
        if (!visitor.isEmpty()) headers.put("X-Goog-Visitor-Id", visitor);
        String text = post(YT_API + "player?prettyPrint=false", body.toString(), userAgent,
                headers);
        return text.isEmpty() ? null : new JSONObject(text);
    }

    /**
     * Короткий GET с Range: 0-0. Готовность потока подтверждают только 200/206,
     * иначе googlevideo отдаёт 403 уже внутри ExoPlayer.
     */
    static int probeStream(String url, String userAgent) {
        HttpURLConnection conn = null;
        try {
            conn = (HttpURLConnection) new URL(url).openConnection();
            conn.setConnectTimeout(4000);
            conn.setReadTimeout(4000);
            conn.setInstanceFollowRedirects(true);
            conn.setRequestMethod("GET");
            conn.setRequestProperty("User-Agent", userAgent);
            conn.setRequestProperty("Range", "bytes=0-0");
            return conn.getResponseCode();
        } catch (Exception e) {
            return -1;
        } finally {
            if (conn != null) conn.disconnect();
        }
    }

    // --- общий запрос списков треков ---

    /** Разбор ответа в треки (интерфейс вынесен отдельным файлом). */
    private void tracksPost(String path, JSONObject body, boolean signedIn,
                            YtTracksParser parser, YtTrackCallback callback) {
        String authorization = signedIn ? store.buildSapisidHash(MUSIC_ORIGIN) : "";
        String cookie = signedIn ? store.cookieHeader() : "";
        new Thread(() -> {
            List<Track> tracks = new ArrayList<>();
            String error = "";
            try {
                Map<String, String> headers = musicHeaders(cookie, authorization);
                String text = post(MUSIC_API + path + "?prettyPrint=false",
                        body.toString(), WEB_UA, headers);
                tracks.addAll(parser.parse(new JSONObject(text)));
            } catch (Exception e) {
                error = e.getMessage() == null ? "Нет связи с YouTube Music" : e.getMessage();
            }
            final List<Track> result = tracks;
            final String message = error;
            main.post(() -> {
                if (!message.isEmpty()) {
                    callback.onError(message);
                } else if (result.isEmpty()) {
                    callback.onError("YouTube Music ничего не нашёл");
                } else {
                    callback.onTracks(result);
                }
            });
        }, "yt-music").start();
    }

    /** Публичный запрос без куков пользователя, с разбором ответа в треки. */
    private List<Track> publicTracks(String url, String body, YtTracksParser parser)
            throws Exception {
        String text = post(url, body, WEB_UA, musicHeaders("", ""));
        if (text.isEmpty()) return new ArrayList<>();
        return parser.parse(new JSONObject(text));
    }

    /** Резервный поиск по www.youtube.com (клиент WEB) с извлечением videoRenderer. */
    private void searchWeb(String query, YtTrackCallback callback) {
        JSONObject body = new JSONObject();
        try {
            JSONObject client = new JSONObject();
            client.put("clientName", "WEB");
            client.put("clientVersion", WEB_CLIENT_VERSION);
            client.put("hl", "ru");
            client.put("gl", "US");
            JSONObject context = new JSONObject();
            context.put("client", client);
            body.put("context", context);
            body.put("query", query);
        } catch (Exception e) {
            fail(callback, "Не удалось собрать запрос");
            return;
        }
        new Thread(() -> {
            List<Track> tracks = new ArrayList<>();
            String error = "";
            try {
                Map<String, String> headers = new HashMap<>();
                headers.put("Content-Type", "application/json; charset=UTF-8");
                headers.put("Origin", "https://www.youtube.com");
                headers.put("Referer", "https://www.youtube.com/");
                headers.put("X-YouTube-Client-Name", "1");
                headers.put("X-YouTube-Client-Version", WEB_CLIENT_VERSION);
                headers.put("Accept-Language", "ru-RU,ru;q=0.9,en-US;q=0.8");
                headers.put("Cookie", CONSENT_COOKIE);
                String text = post(YT_API + "search?prettyPrint=false", body.toString(),
                        WEB_UA, headers);
                tracks.addAll(YtTrackParser.fromVideoRenderers(new JSONObject(text)));
            } catch (Exception e) {
                error = e.getMessage() == null ? "Не удалось найти треки" : e.getMessage();
            }
            final List<Track> result = tracks;
            final String message = error;
            main.post(() -> {
                if (!result.isEmpty()) {
                    callback.onTracks(result);
                } else if (!message.isEmpty()) {
                    callback.onError(message);
                } else {
                    callback.onError("YouTube ничего не нашёл");
                }
            });
        }, "yt-web-search").start();
    }

    private void fail(YtTrackCallback callback, String message) {
        main.post(() -> callback.onError(message));
    }

    // --- HTTP ---

    /** Заголовки music.youtube.com: публичные без куков, личные с куками и SAPISIDHASH. */
    private static Map<String, String> musicHeaders(String cookie, String authorization) {
        Map<String, String> out = new HashMap<>();
        out.put("Content-Type", "application/json; charset=UTF-8");
        out.put("Origin", MUSIC_ORIGIN);
        out.put("Referer", MUSIC_ORIGIN + "/");
        out.put("X-YouTube-Client-Name", "67");
        out.put("X-YouTube-Client-Version", MUSIC_CLIENT_VERSION);
        out.put("Accept-Language", "ru-RU,ru;q=0.9,en-US;q=0.8");
        if (authorization != null && !authorization.isEmpty()) {
            out.put("Cookie", cookie);
            out.put("Authorization", authorization);
            out.put("X-Origin", MUSIC_ORIGIN);
            out.put("X-Goog-AuthUser", "0");
        } else {
            // Публичные запросы идут без куков пользователя: только кука согласия.
            out.put("Cookie", CONSENT_COOKIE);
        }
        return out;
    }

    /** POST с разбором gzip и текстом ошибки при статусе >= 400. */
    private static String post(String urlText, String body, String userAgent,
                               Map<String, String> headers) throws Exception {
        HttpURLConnection conn = (HttpURLConnection) new URL(urlText).openConnection();
        conn.setConnectTimeout(15000);
        conn.setReadTimeout(20000);
        conn.setRequestMethod("POST");
        conn.setDoOutput(true);
        conn.setRequestProperty("User-Agent", userAgent);
        for (Map.Entry<String, String> header : headers.entrySet()) {
            conn.setRequestProperty(header.getKey(), header.getValue());
        }
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        conn.setFixedLengthStreamingMode(bytes.length);
        try (OutputStream out = conn.getOutputStream()) {
            out.write(bytes);
        }
        int status = conn.getResponseCode();
        InputStream raw = status >= 400 ? conn.getErrorStream() : conn.getInputStream();
        String text = "";
        if (raw != null) {
            try (InputStream stream = wrap(raw, conn.getContentEncoding())) {
                ByteArrayOutputStream buffer = new ByteArrayOutputStream();
                byte[] chunk = new byte[4096];
                int read;
                while ((read = stream.read(chunk)) != -1) buffer.write(chunk, 0, read);
                text = buffer.toString(StandardCharsets.UTF_8.name());
            }
        }
        conn.disconnect();
        if (status >= 400) {
            String detail = text.length() > 200 ? text.substring(0, 200) : text;
            throw new Exception("YT HTTP " + status
                    + (detail.isEmpty() ? "" : ": " + detail.trim()));
        }
        return text;
    }

    /** Ответ может прийти gzip-ом даже без просьбы: разворачиваем по заголовку. */
    private static InputStream wrap(InputStream in, String encoding) throws Exception {
        if (encoding != null && encoding.toLowerCase().contains("gzip")) {
            return new GZIPInputStream(in);
        }
        return in;
    }

    // --- клиентские контексты ---

    private static JSONObject musicContext() throws Exception {
        JSONObject client = new JSONObject();
        client.put("clientName", "WEB_REMIX");
        client.put("clientVersion", MUSIC_CLIENT_VERSION);
        client.put("hl", "ru");
        client.put("gl", "US");
        JSONObject context = new JSONObject();
        context.put("client", client);
        return context;
    }

    private static JSONObject vrContext(String visitorData) throws Exception {
        JSONObject client = new JSONObject();
        client.put("clientName", "ANDROID_VR");
        client.put("clientVersion", "1.61.48");
        client.put("androidSdkVersion", 32);
        client.put("deviceMake", "Oculus");
        client.put("deviceModel", "Quest 3");
        client.put("osName", "Android");
        client.put("osVersion", "12L");
        client.put("hl", "en");
        client.put("gl", "US");
        if (visitorData != null && !visitorData.isEmpty()) {
            client.put("visitorData", visitorData);
        }
        JSONObject context = new JSONObject();
        context.put("client", client);
        return context;
    }

    /** Встроенный клиент ТВ: третий шанс, когда мобильные клиенты отдают 403. */
    private static JSONObject tvContext() throws Exception {
        JSONObject client = new JSONObject();
        client.put("clientName", "TVHTML5_SIMPLY_EMBEDDED_PLAYER");
        client.put("clientVersion", "2.0");
        client.put("hl", "en");
        client.put("gl", "US");
        JSONObject thirdParty = new JSONObject();
        thirdParty.put("embedUrl", "https://www.youtube.com/");
        JSONObject context = new JSONObject();
        context.put("client", client);
        context.put("thirdParty", thirdParty);
        return context;
    }

    private static JSONObject iosContext() throws Exception {
        JSONObject client = new JSONObject();
        client.put("clientName", "IOS");
        client.put("clientVersion", "20.10.4");
        client.put("deviceMake", "Apple");
        client.put("deviceModel", "iPhone16,2");
        client.put("osName", "iPhone");
        client.put("osVersion", "18.3.2.22D82");
        client.put("hl", "ru");
        client.put("gl", "US");
        JSONObject context = new JSONObject();
        context.put("client", client);
        return context;
    }
}
