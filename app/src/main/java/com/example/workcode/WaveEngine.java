package com.example.workcode;

import android.os.Handler;
import android.os.Looper;

import androidx.media3.common.MediaItem;
import androidx.media3.session.MediaController;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Движок бесконечной «Моей волны»: держит флаг активности, строит стартовую очередь,
 * догружает онлайн-рекомендации в конец и не трогает обычное воспроизведение.
 */
final class WaveEngine implements OnlineResult {

    private final MainActivity activity;
    private final OnlineProvider provider = new OnlineProvider();
    private final Handler main = new Handler(Looper.getMainLooper());
    /** Уже добавленные названия: защита от повторов при догрузке. */
    private final Set<String> known = new HashSet<>();

    private boolean active;
    private int mood;
    private boolean loading;
    private WaveListener listener;

    WaveEngine(MainActivity activity) {
        this.activity = activity;
    }

    void setListener(WaveListener listener) {
        this.listener = listener;
        if (listener != null) listener.onWaveStateChanged(active);
    }

    boolean isActive() {
        return active;
    }

    int mood() {
        return mood;
    }

    /** Останавливает режим волны (например, пользователь выбрал обычный трек). */
    void deactivate() {
        if (!active) return;
        active = false;
        loading = false;
        if (listener != null) listener.onWaveStateChanged(false);
    }

    /**
     * Запускает поток в выбранном настроении. При уже активной волне просто
     * пересобирает очередь под новое настроение.
     */
    void start(int newMood) {
        mood = newMood;
        active = true;
        loading = false;
        known.clear();
        if (listener != null) listener.onWaveStateChanged(true);

        LibraryStore store = activity.store();
        List<Track> seeds = new ArrayList<>();
        if (mood == 1) {
            // «Любимое»: избранное и треки из плейлистов.
            for (Long id : store.favorites()) addSeed(seeds, store, id);
            for (List<Long> ids : store.allPlaylists().values()) {
                for (Long id : ids) addSeed(seeds, store, id);
            }
        } else if (mood == 0) {
            // «Для вас»: микс медиатеки и избранного.
            if (activity.tracks() != null) seeds.addAll(activity.tracks());
            for (Long id : store.favorites()) addSeed(seeds, store, id);
        } else {
            // Настроение или жанр: локальные треки, кроме «Незнакомого».
            if (!WaveMood.onlineFirst(mood) && activity.tracks() != null) {
                seeds.addAll(activity.tracks());
            }
        }

        Collections.shuffle(seeds);
        if (!seeds.isEmpty()) {
            activity.playTracks(seeds, 0);
            for (Track t : seeds) known.add(t.title.toLowerCase());
        }
        loadMore();
    }

    private void addSeed(List<Track> out, LibraryStore store, long id) {
        Track t = activity.trackById(id);
        if (t != null) out.add(t);
    }

    /** Порция рекомендаций: запрашиваем, если поток активен и ничего не грузится. */
    void loadMore() {
        if (!active || loading) return;
        loading = true;
        // Приоритет источников: YouTube Music → VK → обычная онлайн-подборка.
        if (OnlineSources.current(activity) == OnlineSources.YOUTUBE) {
            new YtMusicProvider(new YtAuthStore(activity))
                    .getRadioTracks(ytSeed(), new WaveYtResult(this));
            return;
        }
        // С подключённым VK поток идёт по рекомендациям VK Музыки.
        VkAuthStore vk = new VkAuthStore(activity);
        if (vk.isConnected()) {
            new VkMusicProvider(vk).getRecommendations(25, new WaveVkResult(this));
            return;
        }
        provider.fetchPage(WaveMood.onlineQuery(mood), 1, new HashSet<>(), this);
    }

    /** Семя радио YT: последний прослушанный YT-трек или первый трек чартов. */
    private String ytSeed() {
        MediaController controller = activity.player();
        if (controller != null) {
            MediaItem current = controller.getCurrentMediaItem();
            if (current != null && current.localConfiguration != null) {
                String id = YtTrackParser.videoIdOf(
                        current.localConfiguration.uri.toString());
                if (!id.isEmpty()) return id;
            }
        }
        List<Track> library = activity.tracks();
        if (library != null) {
            for (Track t : library) {
                String id = YtTrackParser.videoIdOf(t.data);
                if (!id.isEmpty()) return id;
            }
        }
        return "";
    }

    /** Радио YT не ответило: продолжаем прежней подборкой. */
    void onYtRadioEmpty() {
        loading = false;
        loadOnlineFallback();
    }

    /** VK не ответил: продолжаем обычной онлайн-подборкой. */
    void loadOnlineFallback() {
        if (!active) return;
        loading = true;
        provider.fetchPage(WaveMood.onlineQuery(mood), 1, new HashSet<>(), this);
    }

    /** Вызывается при смене трека: у конца очереди догружает следующую порцию. */
    void onMediaItemTransition(MediaController controller) {
        if (!active || controller == null) return;
        int left = controller.getMediaItemCount() - controller.getCurrentMediaItemIndex() - 1;
        if (left <= 2) loadMore();
    }

    @Override
    public void onResult(List<Track> tracks) {
        loading = false;
        if (!active || tracks == null || tracks.isEmpty()) return;
        List<Track> fresh = new ArrayList<>();
        for (Track t : tracks) {
            if (known.add(t.title.toLowerCase())) fresh.add(t);
        }
        if (fresh.isEmpty()) return;
        Collections.shuffle(fresh);

        LibraryStore store = activity.store();
        List<MediaItem> items = new ArrayList<>();
        for (Track t : fresh) {
            store.cacheTrack(t);
            items.add(activity.toMediaItem(t));
        }
        MediaController controller = activity.player();
        if (controller == null) return;
        // Добавляем в конец, текущий трек не прерываем.
        controller.addMediaItems(items);
    }

    @Override
    public void onError(String message) {
        loading = false;
        // Нет сети: поток продолжается по уже собранной очереди.
    }
}
