package com.example.workcode;

import android.app.PendingIntent;
import android.content.Intent;

import androidx.annotation.OptIn;
import androidx.media3.common.Player;
import androidx.media3.common.util.UnstableApi;
import androidx.media3.datasource.DefaultHttpDataSource;
import androidx.media3.datasource.ResolvingDataSource;
import androidx.media3.exoplayer.ExoPlayer;
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory;
import androidx.media3.session.DefaultMediaNotificationProvider;
import androidx.media3.session.MediaSession;
import androidx.media3.session.MediaSessionService;

/**
 * Фоновое воспроизведение: MediaSessionService держит ExoPlayer живым,
 * когда приложение свёрнуто, и показывает уведомление с кнопками управления.
 */
@OptIn(markerClass = UnstableApi.class)
public class PlaybackService extends MediaSessionService {

    private MediaSession session;

    @Override
    public void onCreate() {
        super.onCreate();
        // HTTP-источник без фиксированного UA: иначе он перезапишет User-Agent из DataSpec
        // и YouTube ответит 403. UA подставляет PlaybackDataSourceResolver по домену.
        DefaultHttpDataSource.Factory http = new DefaultHttpDataSource.Factory()
                .setAllowCrossProtocolRedirects(true)
                .setConnectTimeoutMs(15000)
                .setReadTimeoutMs(20000)
                .setUserAgent(null);
        // ytmusic:// разрешается лениво, VK-домены получают UA сессии VK.
        ExoPlayer player = new ExoPlayer.Builder(this)
                .setMediaSourceFactory(new DefaultMediaSourceFactory(
                        new ResolvingDataSource.Factory(http,
                                new PlaybackDataSourceResolver(this))))
                .build();

        // Нажатие на уведомление открывает MainActivity без дубликата.
        Intent open = new Intent(this, MainActivity.class)
                .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP | Intent.FLAG_ACTIVITY_CLEAR_TOP)
                .putExtra(MainActivity.EXTRA_OPEN_PLAYER, true);
        PendingIntent activity = PendingIntent.getActivity(this, 0, open,
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);

        session = new MediaSession.Builder(this, player)
                .setSessionActivity(activity)
                .build();

        // Уведомление с фирменной иконкой эквалайзера в статус-баре.
        DefaultMediaNotificationProvider provider =
                new DefaultMediaNotificationProvider.Builder(this).build();
        provider.setSmallIcon(R.drawable.ic_stat_wave);
        setMediaNotificationProvider(provider);
    }

    @Override
    public void onDestroy() {
        if (session != null) {
            session.getPlayer().release();
            session.release();
            session = null;
        }
        super.onDestroy();
    }

    @Override
    public MediaSession onGetSession(MediaSession.ControllerInfo controllerInfo) {
        return session;
    }

    @Override
    public void onTaskRemoved(Intent rootIntent) {
        Player player = session == null ? null : session.getPlayer();
        if (player != null && player.isPlaying()) {
            // Музыка играет: оставляем сервис в фоне с активным уведомлением.
            super.onTaskRemoved(rootIntent);
            return;
        }
        // Пауза или пустой плеер: сервис больше не нужен.
        if (session != null) {
            session.getPlayer().stop();
        }
        stopSelf();
        super.onTaskRemoved(rootIntent);
    }
}
