package com.example.workcode;

import android.Manifest;
import android.content.ComponentName;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.view.WindowCompat;
import androidx.fragment.app.Fragment;
import androidx.media3.common.MediaItem;
import androidx.media3.common.MediaMetadata;
import androidx.media3.common.PlaybackException;
import androidx.media3.common.Player;
import androidx.media3.session.MediaController;
import androidx.media3.session.SessionToken;

import com.google.common.util.concurrent.ListenableFuture;
import com.google.common.util.concurrent.MoreExecutors;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

/** Главный экран музыкального плеера: вкладки, мини-плеер и разрешение на медиатеку. */
public class MainActivity extends AppCompatActivity implements Player.Listener {

    private static final int REQ_AUDIO = 10;
    private static final int REQ_NOTIFICATIONS = 11;

    /** Открыть экран плеера (из уведомления). */
    static final String EXTRA_OPEN_PLAYER = "open_player";

    private MediaController controller;
    private LibraryStore store;
    private List<Track> tracks;

    private View miniPlayer;
    private TextView miniTitle;
    private TextView miniArtist;
    private ImageButton miniPlay;
    private com.google.android.material.imageview.ShapeableImageView miniCover;
    private SeekBar miniSeek;
    private boolean draggingMini;
    private LinearLayout tabLibrary;
    private LinearLayout tabSearch;
    private LinearLayout tabCollection;
    private LinearLayout tabOnline;
    private ImageView tabLibraryIcon;
    private TextView tabLibraryLabel;
    private ImageView tabSearchIcon;
    private TextView tabSearchLabel;
    private ImageView tabCollectionIcon;
    private TextView tabCollectionLabel;
    private ImageView tabOnlineIcon;
    private TextView tabOnlineLabel;

    private LibraryFragment libraryFragment;
    private SearchFragment searchFragment;
    private CollectionFragment collectionFragment;
    private OnlineFragment onlineFragment;

    private ProgressTicker progressTicker;
    private boolean started;

    @Override
    protected void onStart() {
        super.onStart();
        // Тикер запускается только после фактического подключения MediaController.
        started = true;
        if (controller != null) startProgressTicker();
    }

    @Override
    protected void onStop() {
        super.onStop();
        started = false;
        stopProgressTicker();
    }

    /** Обновляет прогресс мини-плеера, пока приложение видимо и контроллер готов. */
    private void startProgressTicker() {
        if (progressTicker != null) return;
        progressTicker = new ProgressTicker(() -> {
            if (controller != null) updateMiniProgress(controller);
        });
        progressTicker.start();
    }

    private void stopProgressTicker() {
        if (progressTicker != null) {
            progressTicker.stop();
            progressTicker = null;
        }
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        installCrashHandler();
        super.onCreate(savedInstanceState);

        // Контент не уходит под системные панели: статус-бар берёт цвет из темы.
        WindowCompat.setDecorFitsSystemWindows(getWindow(), true);
        setContentView(R.layout.activity_main);
        applyWindowInsets();

        store = new LibraryStore(this);
        // Подсказка «Загрузка…» показывается только первые два раза за всё время,
        // поэтому при запуске ничего не сбрасываем.
        connectToPlaybackService();

        miniPlayer = findViewById(R.id.miniPlayer);
        miniTitle = findViewById(R.id.miniTitle);
        miniArtist = findViewById(R.id.miniArtist);
        miniPlay = findViewById(R.id.miniPlay);
        miniCover = findViewById(R.id.miniCover);
        miniSeek = findViewById(R.id.miniSeek);
        miniSeek.setOnSeekBarChangeListener(new MiniSeekListener(this));
        tabLibrary = findViewById(R.id.tabLibrary);
        tabSearch = findViewById(R.id.tabSearch);
        tabCollection = findViewById(R.id.tabCollection);
        tabOnline = findViewById(R.id.tabOnline);
        tabLibraryIcon = findViewById(R.id.tabLibraryIcon);
        tabLibraryLabel = findViewById(R.id.tabLibraryLabel);
        tabSearchIcon = findViewById(R.id.tabSearchIcon);
        tabSearchLabel = findViewById(R.id.tabSearchLabel);
        tabCollectionIcon = findViewById(R.id.tabCollectionIcon);
        tabCollectionLabel = findViewById(R.id.tabCollectionLabel);
        tabOnlineIcon = findViewById(R.id.tabOnlineIcon);
        tabOnlineLabel = findViewById(R.id.tabOnlineLabel);

        libraryFragment = new LibraryFragment();
        searchFragment = new SearchFragment();
        collectionFragment = new CollectionFragment();
        onlineFragment = new OnlineFragment();

        tabLibrary.setOnClickListener(v -> showTab(0));
        tabSearch.setOnClickListener(v -> showTab(1));
        tabCollection.setOnClickListener(v -> showTab(2));
        tabOnline.setOnClickListener(v -> showTab(3));

        miniPlay.setOnClickListener(v -> togglePlayback());
        findViewById(R.id.miniNext).setOnClickListener(v -> {
            if (controller != null) controller.seekToNextMediaItem();
        });
        miniPlayer.setOnClickListener(v -> openPlayer());

        showTab(0);
        requestAudioPermission();
        handlePlayerIntent(getIntent());
    }

    /** Из уведомления: сразу открыть экран плеера. */
    private void handlePlayerIntent(android.content.Intent intent) {
        if (intent == null || !intent.getBooleanExtra(EXTRA_OPEN_PLAYER, false)) return;
        intent.removeExtra(EXTRA_OPEN_PLAYER);
        openPlayer();
    }

    @Override
    protected void onNewIntent(@NonNull android.content.Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        // Activity уже открыта: не создаём дубликат, просто показываем плеер.
        handlePlayerIntent(intent);
    }

    /** Светлые иконки системных панелей на тёмном фоне. */
    private void applyWindowInsets() {
        androidx.core.view.WindowInsetsControllerCompat controller =
                WindowCompat.getInsetsController(getWindow(), getWindow().getDecorView());
        controller.setAppearanceLightStatusBars(false);
        controller.setAppearanceLightNavigationBars(false);
    }

    /** Подключается к фоновому сервису воспроизведения. */
    private void connectToPlaybackService() {
        SessionToken token = new SessionToken(this,
                new ComponentName(this, PlaybackService.class));
        ListenableFuture<MediaController> future = new MediaController.Builder(this, token).buildAsync();
        future.addListener(() -> {
            try {
                controller = future.get();
                controller.addListener(this);
                // Тикер прогресса мини-плеера запускается только с подключённым контроллером.
                if (started) startProgressTicker();
            } catch (Exception e) {
                controller = null;
            }
        }, MoreExecutors.directExecutor());
    }

    private void installCrashHandler() {
        final Thread.UncaughtExceptionHandler previous = Thread.getDefaultUncaughtExceptionHandler();
        Thread.setDefaultUncaughtExceptionHandler((thread, error) -> {
            CrashLog.write(getApplicationContext(), error);
            if (previous != null) previous.uncaughtException(thread, error);
        });
    }

    private void requestAudioPermission() {
        String permission = Build.VERSION.SDK_INT >= 33
                ? Manifest.permission.READ_MEDIA_AUDIO
                : Manifest.permission.READ_EXTERNAL_STORAGE;
        boolean needAudio = ContextCompat.checkSelfPermission(this, permission)
                != PackageManager.PERMISSION_GRANTED;
        if (!needAudio) {
            loadLibrary();
            requestNotificationPermission();
            return;
        }
        requestPermissions(new String[]{permission}, REQ_AUDIO);
        // Уведомление о воспроизведении (13+) просим отдельным диалогом после медиатеки.
        requestNotificationPermission();
    }

    /** Однократный запрос POST_NOTIFICATIONS на Android 13+. */
    private void requestNotificationPermission() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return;
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                == PackageManager.PERMISSION_GRANTED) {
            return;
        }
        requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS},
                REQ_NOTIFICATIONS);
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions,
                                           @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQ_AUDIO) {
            // Даже без разрешения экраны остаются рабочими (покажут пустой список).
            loadLibrary();
        }
    }

    private void loadLibrary() {
        tracks = MediaLibrary.load(this);
        libraryFragment.setTracks(tracks);
        searchFragment.setTracks(tracks);
        collectionFragment.setData(store, tracks);
    }

    /** Повторное сканирование медиатеки по запросу экрана «Моя волна». */
    void reloadLibrary() {
        loadLibrary();
    }

    /** Единый движок бесконечной «Моей волны» на всё приложение. */
    WaveEngine waveEngine() {
        if (wave == null) wave = new WaveEngine(this);
        return wave;
    }

    private WaveEngine wave;

    /** Поиск трека по идентификатору: медиатека или кэш онлайн-метаданных. */
    Track trackById(long id) {
        if (tracks != null) {
            for (Track t : tracks) {
                if (t.id == id) return t;
            }
        }
        return store == null ? null : store.cachedTrack(id);
    }

    void showTab(int tab) {
        int active = getColor(R.color.accent);
        int inactive = getColor(R.color.nav_inactive);

        // Активный таб: залитая иконка и жёлтый цвет. Неактивный: контурная и серая.
        tabLibraryIcon.setImageResource(tab == 0 ? R.drawable.ic_nav_home_filled : R.drawable.ic_nav_home);
        tabSearchIcon.setImageResource(tab == 1 ? R.drawable.ic_search_filled : R.drawable.ic_search);
        tabCollectionIcon.setImageResource(tab == 2 ? R.drawable.ic_library_filled : R.drawable.ic_library);
        tabOnlineIcon.setImageResource(tab == 3 ? R.drawable.ic_cloud_filled : R.drawable.ic_cloud);

        tabLibraryIcon.setColorFilter(tab == 0 ? active : inactive);
        tabLibraryLabel.setTextColor(tab == 0 ? active : inactive);
        tabSearchIcon.setColorFilter(tab == 1 ? active : inactive);
        tabSearchLabel.setTextColor(tab == 1 ? active : inactive);
        tabCollectionIcon.setColorFilter(tab == 2 ? active : inactive);
        tabCollectionLabel.setTextColor(tab == 2 ? active : inactive);
        tabOnlineIcon.setColorFilter(tab == 3 ? active : inactive);
        tabOnlineLabel.setTextColor(tab == 3 ? active : inactive);

        Fragment target;
        if (tab == 0) target = libraryFragment;
        else if (tab == 1) target = searchFragment;
        else if (tab == 2) target = collectionFragment;
        else target = onlineFragment;

        getSupportFragmentManager().beginTransaction()
                .replace(R.id.content, target)
                .commit();
    }

    // --- управление воспроизведением ---

    /** Очередь из списка треков, начиная с указанного места. */
    void playTracks(List<Track> list, int index) {
        if (controller == null || list == null || list.isEmpty()) return;
        int safe = Math.max(0, Math.min(index, list.size() - 1));
        Track selected = list.get(safe);

        // Уже играет этот трек: только пауза/продолжение, без перезапуска очереди.
        if (isCurrentTrack(selected)) {
            if (controller.isPlaying()) {
                controller.pause();
            } else {
                if (controller.getPlaybackState() == Player.STATE_ENDED) controller.seekTo(0);
                controller.play();
            }
            return;
        }

        List<MediaItem> items = new ArrayList<>();
        for (Track t : list) items.add(toMediaItem(t));
        controller.setMediaItems(items, safe, 0L);
        controller.prepare();
        controller.play();
        miniPlayer.setVisibility(View.VISIBLE);
    }

    /** Совпадает ли трек с текущим элементом плеера (по источнику воспроизведения). */
    private boolean isCurrentTrack(Track track) {
        if (controller == null || track == null) return false;
        MediaItem current = controller.getCurrentMediaItem();
        if (current == null || current.localConfiguration == null) return false;
        Uri uri = current.localConfiguration.uri;
        return uri != null && uri.toString().equals(track.data);
    }

    MediaItem toMediaItem(Track t) {
        // Локальные треки приходят как content:// URI, онлайн-треки как http(s)-ссылка,
        // YouTube Music как ytmusic://<videoId> (разрешается позже в DataSource).
        Uri uri;
        String data = t.data;
        if (data.startsWith("http://") || data.startsWith("https://")
                || data.startsWith("content://") || data.startsWith("file://")
                || data.startsWith("ytmusic://")) {
            uri = Uri.parse(data);
        } else {
            uri = Uri.fromFile(new File(data));
        }
        MediaMetadata.Builder meta = new MediaMetadata.Builder()
                .setTitle(t.title)
                .setArtist(t.artist)
                .setAlbumTitle(t.album);        // Обложка для шторки и экрана блокировки: URL онлайн-трека или album art локального.
        Uri artwork = artworkUri(t);
        if (artwork != null) {
            meta.setArtworkUri(artwork);
        } else {
            // Нет обложки: тёмная заглушка, чтобы система не рисовала иконку поверх бейджа.
            meta.setArtworkData(ArtworkPlaceholder.png(),
                    MediaMetadata.PICTURE_TYPE_FRONT_COVER);
        }
        MediaItem.Builder item = new MediaItem.Builder().setUri(uri).setMediaMetadata(meta.build());
        return item.build();
    }

    /**
     * URI обложки для уведомления и экрана блокировки: онлайн-URL, если есть,
     * иначе обложка альбома из MediaStore. Если обложки нет, возвращаем null:
     * системный плеер покажет свой фон без дублирующей иконки-заглушки.
     */
    private Uri artworkUri(Track t) {
        if (!t.cover.isEmpty()) return Uri.parse(t.cover);
        Uri albumArt = android.content.ContentUris.withAppendedId(
                Uri.parse("content://media/external/audio/albumart"), t.id);
        try (java.io.InputStream in = getContentResolver().openInputStream(albumArt)) {
            return in == null ? null : albumArt;
        } catch (Exception e) {
            return null;
        }
    }

    private void togglePlayback() {
        if (controller == null) return;
        if (controller.isPlaying()) controller.pause();
        else controller.play();
    }

    MediaController player() {
        return controller;
    }

    LibraryStore store() {
        return store;
    }

    List<Track> tracks() {
        return tracks;
    }

    /** Библиотека для других экранов (например, «Моей волны»). */
    public List<Track> localTracks() {
        return tracks;
    }

    private void openPlayer() {
        if (controller == null || controller.getCurrentMediaItem() == null) return;
        PlayerScreenFragment fragment = PlayerScreenFragment.newInstance();
        getSupportFragmentManager().beginTransaction()
                .setCustomAnimations(
                        android.R.anim.fade_in, android.R.anim.fade_out,
                        android.R.anim.fade_in, android.R.anim.fade_out)
                .add(android.R.id.content, fragment)
                .addToBackStack(null)
                .commit();
    }

    // --- события плеера ---

    /**
     * Ошибка воспроизведения: показываем причину и, если в очереди есть следующий
     * трек, переходим к нему вместо падения плеера.
     */
    @Override
    public void onPlayerError(PlaybackException error) {
        // Протухшая ссылка googlevideo: 403 означает, что кэш нужно сбросить.
        String detail = PlaybackErrorText.describe(error);
        if (detail.contains("403") && controller != null) {
            MediaItem item = controller.getCurrentMediaItem();
            if (item != null && item.localConfiguration != null) {
                String videoId = PlaybackDataSourceResolver.videoIdOf(
                        item.localConfiguration.uri);
                YtStreamCache.invalidate(videoId);
            }
        }
        Toast.makeText(this, "Не удалось воспроизвести трек: " + detail,
                Toast.LENGTH_SHORT).show();
        if (controller != null
                && controller.getCurrentMediaItemIndex() < controller.getMediaItemCount() - 1) {
            controller.seekToNextMediaItem();
        }
    }

    @Override
    public void onMediaItemTransition(MediaItem mediaItem, int reason) {
        // Бесконечная лента: у конца очереди догружаем следующую порцию.
        if (libraryFragment != null) libraryFragment.onMediaItemTransition();
        if (mediaItem == null) return;
        MediaMetadata md = mediaItem.mediaMetadata;
        miniPlayer.setVisibility(View.VISIBLE);

        // Плавная смена названия и исполнителя.
        animateText(miniTitle, md.title == null ? "" : md.title.toString());
        animateText(miniArtist, md.artist == null ? "" : md.artist.toString());

        // Обложка: плавное появление после загрузки.
        miniCover.setAlpha(0f);
        Track match = findTrack(md.title == null ? "" : md.title.toString());
        if (match != null) {
            AlbumArt.loadAsync(this, match, bitmap -> showCover(bitmap));
        } else if (md.artworkUri != null) {
            AlbumArt.loadUrlAsync(md.artworkUri.toString(), bitmap -> showCover(bitmap));
        } else {
            miniCover.setImageResource(R.drawable.cover_gradient_placeholder);
            miniCover.animate().alpha(1f).setDuration(220).start();
        }
    }

    /** Появление обложки с fade-in. */
    private void showCover(android.graphics.Bitmap bitmap) {
        if (bitmap != null) {
            miniCover.setImageBitmap(bitmap);
        } else {
            miniCover.setImageResource(R.drawable.cover_gradient_placeholder);
        }
        miniCover.animate().alpha(1f).setDuration(220).start();
    }

    /** Смена текста с коротким затуханием. */
    private void animateText(TextView view, String value) {
        view.animate().alpha(0f).setDuration(90).withEndAction(() -> {
            view.setText(value);
            view.animate().alpha(1f).setDuration(140).start();
        }).start();
    }

    private Track findTrack(String title) {
        if (tracks == null) return null;
        for (Track t : tracks) {
            if (t.title.equals(title)) return t;
        }
        return null;
    }

    @Override
    public void onIsPlayingChanged(boolean isPlaying) {
        int icon = isPlaying ? R.drawable.ic_pause_small : R.drawable.ic_play_small;
        miniPlay.setImageResource(icon);
        // Деликатная реакция на смену состояния.
        miniPlay.setScaleX(0.85f);
        miniPlay.setScaleY(0.85f);
        miniPlay.animate().scaleX(1f).scaleY(1f).setDuration(150).start();
    }

    @Override
    public void onEvents(Player player, Player.Events events) {
        updateMiniProgress(player);
    }

    /** Обновляет полосу прогресса мини-плеера по реальной позиции. */
    private void updateMiniProgress(Player player) {
        if (miniSeek == null || draggingMini) return;
        long dur = player.getDuration();
        long pos = player.getCurrentPosition();
        if (dur <= 0) return;
        miniSeek.setMax((int) dur);
        // Плавное движение к реальной позиции (тик раз в 200 мс).
        android.animation.ObjectAnimator animator =
                android.animation.ObjectAnimator.ofInt(miniSeek, "progress",
                        miniSeek.getProgress(), (int) pos);
        animator.setDuration(200);
        animator.setInterpolator(new android.view.animation.LinearInterpolator());
        animator.start();
    }

    /** Вызывается из MiniSeekListener. */
    void setMiniDragging(boolean value) {
        draggingMini = value;
    }

    /** Перемотка из мини-плеера. */
    void seekMini(int ms) {
        if (controller != null) controller.seekTo(ms);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (controller != null) {
            controller.removeListener(this);
            controller.release();
            controller = null;
        }
    }
}
