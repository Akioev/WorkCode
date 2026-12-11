package com.example.workcode;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.media3.common.MediaItem;
import androidx.media3.common.MediaMetadata;
import androidx.media3.session.MediaController;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.bottomsheet.BottomSheetDialog;

import java.util.ArrayList;
import java.util.List;

/** Полноэкранный плеер: обложка, название, перемотка и управление. */
public class PlayerScreenFragment extends Fragment {

    private MediaController controller;
    private TextView title;
    private TextView artist;
    private TextView position;
    private TextView total;
    private ImageButton playPause;
    private ImageButton favoriteButton;
    private SeekBar waveform;
    private ImageView coverView;
    private ProgressTicker ticker;
    private View root;

    static PlayerScreenFragment newInstance() {
        return new PlayerScreenFragment();
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup parent,
                             @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_player, parent, false);
        root = view;
        controller = ((MainActivity) requireActivity()).player();

        title = view.findViewById(R.id.playerTitle);
        artist = view.findViewById(R.id.playerArtist);
        position = view.findViewById(R.id.position);
        total = view.findViewById(R.id.total);
        playPause = view.findViewById(R.id.playPause);
        favoriteButton = view.findViewById(R.id.favorite);
        coverView = view.findViewById(R.id.cover);

        refreshTrack();
        setPlayIcon(false);

        view.findViewById(R.id.close).setOnClickListener(v -> closeWithAnimation());

        playPause.setOnClickListener(v -> {
            if (controller == null) return;
            if (controller.isPlaying()) controller.pause();
            else controller.play();
            setPlayIcon(true);
        });

        view.findViewById(R.id.prev).setOnClickListener(v -> {
            if (controller != null) {
                if (controller.getCurrentPosition() > 3000L) controller.seekTo(0);
                else controller.seekToPreviousMediaItem();
            }
            refreshTrack();
        });
        view.findViewById(R.id.next).setOnClickListener(v -> {
            if (controller != null) controller.seekToNextMediaItem();
            refreshTrack();
        });

        // Пружинистый отклик центральных кнопок управления.
        PressScale.attach(playPause, view.findViewById(R.id.prev), view.findViewById(R.id.next));

        final ImageButton shuffle = view.findViewById(R.id.shuffle);
        tintMode(shuffle, controller != null && controller.getShuffleModeEnabled());
        shuffle.setOnClickListener(v -> {
            if (controller == null) return;
            boolean on = !controller.getShuffleModeEnabled();
            controller.setShuffleModeEnabled(on);
            tintMode(shuffle, on);
        });

        final ImageButton repeat = view.findViewById(R.id.repeat);
        tintMode(repeat, controller != null && controller.getRepeatMode() != 0);
        repeat.setOnClickListener(v -> {
            if (controller == null) return;
            boolean on = controller.getRepeatMode() == 0;
            controller.setRepeatMode(on
                    ? androidx.media3.common.Player.REPEAT_MODE_ALL
                    : androidx.media3.common.Player.REPEAT_MODE_OFF);
            tintMode(repeat, on);
        });

        waveform = view.findViewById(R.id.waveform);
        waveform.setOnSeekBarChangeListener(new PlayerSeekListener(this));
        // Горизонтальная перемотка не должна уступать свайпу закрытия.
        waveform.setOnTouchListener((v, event) -> {
            switch (event.getActionMasked()) {
                case android.view.MotionEvent.ACTION_DOWN:
                case android.view.MotionEvent.ACTION_MOVE:
                    v.getParent().requestDisallowInterceptTouchEvent(true);
                    break;
                case android.view.MotionEvent.ACTION_UP:
                case android.view.MotionEvent.ACTION_CANCEL:
                    v.getParent().requestDisallowInterceptTouchEvent(false);
                    break;
                default:
                    break;
            }
            return false;
        });

        refreshFavorite();
        favoriteButton.setOnClickListener(v -> toggleFavorite());

        // «Ещё»: меню трека в тёмной шторке.
        view.findViewById(R.id.more).setOnClickListener(v -> showTrackMenu());
        // «Очередь»: текущая очередь воспроизведения.
        view.findViewById(R.id.queue).setOnClickListener(v -> showQueue());

        // Свайп вниз закрывает экран; открытие снизу вверх.
        root.setOnTouchListener(new PlayerSwipeDismiss(root, this::closeNow));
        root.setTranslationY(root.getResources().getDisplayMetrics().heightPixels);
        root.animate().translationY(0f).setDuration(260)
                .setInterpolator(new android.view.animation.DecelerateInterpolator())
                .start();

        // Системная кнопка «Назад» тоже уводит экран вниз с анимацией.
        requireActivity().getOnBackPressedDispatcher().addCallback(
                getViewLifecycleOwner(), new PlayerBackCallback(this::closeWithAnimation));

        ticker = new ProgressTicker(this::updateProgress);
        return view;
    }

    /** Закрытие со стрелкой вниз: экран плавно уезжает, затем фрагмент снимается. */
    private void closeWithAnimation() {
        if (root == null) {
            closeNow();
            return;
        }
        root.animate().translationY(root.getHeight())
                .setDuration(220)
                .setInterpolator(new android.view.animation.AccelerateInterpolator())
                .withEndAction(this::closeNow)
                .start();
    }

    private void closeNow() {
        if (isAdded()) {
            requireActivity().getSupportFragmentManager().popBackStack();
        }
    }

    /** Кнопка «Назад»: сначала плавно уезжаем, потом закрываемся. */
    boolean handleBack() {
        closeWithAnimation();
        return true;
    }

    private boolean isPlaying() {
        return controller != null && controller.isPlaying();
    }

    /** Плавно меняет иконку Play/Pause: лёгкое сжатие и смена картинки. */
    private void setPlayIcon(boolean animate) {
        if (playPause == null) return;
        boolean playing = isPlaying();
        if (!animate) {
            playPause.setImageResource(playing ? R.drawable.ic_pause : R.drawable.ic_play);
            return;
        }
        playPause.animate().scaleX(0.85f).scaleY(0.85f).setDuration(90)
                .withEndAction(() -> {
                    playPause.setImageResource(playing ? R.drawable.ic_pause : R.drawable.ic_play);
                    playPause.animate().scaleX(1f).scaleY(1f).setDuration(120).start();
                }).start();
    }

    /** Активный режим жёлтый, неактивный серый. */
    private void tintMode(ImageButton button, boolean active) {
        int color = getResources().getColor(active ? R.color.accent : R.color.text_inactive, null);
        button.setColorFilter(color);
        button.animate().alpha(1f).setDuration(150).start();
    }

    private void refreshTrack() {
        if (controller == null || title == null) return;
        MediaItem item = controller.getCurrentMediaItem();
        if (item == null) return;
        MediaMetadata md = item.mediaMetadata;
        title.setText(md.title == null ? "Без названия" : md.title);
        artist.setText(md.artist == null ? "" : md.artist);
        if (playPause != null) {
            playPause.setImageResource(isPlaying() ? R.drawable.ic_pause : R.drawable.ic_play);
        }
        loadCover();
    }

    /** Ищет трек в библиотеке Activity по названию (для обложки и избранного). */
    private Track currentLibraryTrack() {
        if (controller == null || !(getActivity() instanceof MainActivity)) return null;
        MediaItem item = controller.getCurrentMediaItem();
        if (item == null || item.mediaMetadata.title == null) return null;
        String trackTitle = item.mediaMetadata.title.toString();
        List<Track> all = ((MainActivity) getActivity()).tracks();
        if (all == null) return null;
        for (Track t : all) {
            if (t.title.equals(trackTitle)) return t;
        }
        return null;
    }

    private void loadCover() {
        if (coverView == null) return;
        Track t = currentLibraryTrack();
        if (t == null) {
            // Онлайн-трека нет в медиатеке: берём обложку из метаданных плеера.
            loadRemoteCover();
            return;
        }
        AlbumArt.loadAsync(requireContext(), t, bitmap -> showCover(bitmap));
    }

    /** Сетевая обложка (http/https) текущего элемента очереди через общий загрузчик. */
    private void loadRemoteCover() {
        if (controller == null) {
            showCover(null);
            return;
        }
        MediaItem item = controller.getCurrentMediaItem();
        MediaMetadata md = item == null ? null : item.mediaMetadata;
        String url = md == null || md.artworkUri == null ? "" : md.artworkUri.toString();
        if (!url.startsWith("http://") && !url.startsWith("https://")) {
            showCover(null);
            return;
        }
        AlbumArt.loadUrlAsync(url, bitmap -> showCover(bitmap));
    }

    private void showCover(android.graphics.Bitmap bitmap) {
        if (coverView == null) return;
        if (bitmap != null) {
            coverView.setImageBitmap(bitmap);
            coverView.setVisibility(View.VISIBLE);
        } else {
            coverView.setImageDrawable(null);
            coverView.setVisibility(View.GONE);
        }
    }

    private void updateProgress() {
        if (controller == null || waveform == null) return;
        long pos = controller.getCurrentPosition();
        long dur = controller.getDuration();
        if (dur > 0 && !dragging) {
            waveform.setMax((int) dur);
            waveform.setProgress((int) pos);
            total.setText(format(dur));
        }
        position.setText(format(pos));
    }

    private boolean dragging;

    /** Вызывается из PlayerSeekListener. */
    void setSeeking(boolean value) {
        dragging = value;
    }

    /** Перемотка из полосы прогресса. */
    void seekTo(int ms) {
        if (controller != null) controller.seekTo(ms);
    }

    static String format(long ms) {
        if (ms <= 0) return "0:00";
        long total = ms / 1000L;
        return String.format("%d:%02d", total / 60, total % 60);
    }

    // --- избранное ---

    /** Жёлтое залитое сердце, если трек в избранном, иначе контурное серое. */
    private void refreshFavorite() {
        if (favoriteButton == null) return;
        boolean on = false;
        Track t = currentLibraryTrack();
        if (t != null && getActivity() instanceof MainActivity) {
            on = ((MainActivity) getActivity()).store().isFavorite(t.id);
        }
        favoriteButton.setImageResource(on ? R.drawable.ic_heart_filled : R.drawable.ic_heart);
        favoriteButton.setColorFilter(getResources().getColor(
                on ? R.color.accent : R.color.text_inactive, null));
    }

    private void toggleFavorite() {
        Track t = currentLibraryTrack();
        if (t == null || !(getActivity() instanceof MainActivity)) {
            Toast.makeText(getContext(), "Трек не найден в библиотеке",
                    Toast.LENGTH_SHORT).show();
            return;
        }
        ((MainActivity) getActivity()).store().toggleFavorite(t.id);
        refreshFavorite();
        // Лёгкий bounce.
        favoriteButton.animate().scaleX(1.15f).scaleY(1.15f).setDuration(120)
                .withEndAction(() ->
                        favoriteButton.animate().scaleX(1f).scaleY(1f).setDuration(120).start())
                .start();
    }

    // --- шторки ---

    /** Меню текущего трека: избранное и добавление в плейлист. */
    private void showTrackMenu() {
        Track t = currentLibraryTrack();
        MediaItem item = controller == null ? null : controller.getCurrentMediaItem();
        MediaMetadata md = item == null ? null : item.mediaMetadata;
        String trackTitle = md == null || md.title == null ? "Без названия" : md.title.toString();
        String trackArtist = md == null || md.artist == null ? "" : md.artist.toString();

        new TrackMenuSheet(this, t, trackTitle, trackArtist, this::refreshFavorite).show();
    }

    /** Выбор плейлиста (или создание нового) для текущего трека. */
    private void showPlaylistPicker(String trackTitle, Track t) {
        if (!(getActivity() instanceof MainActivity)) return;
        LibraryStore store = ((MainActivity) getActivity()).store();
        BottomSheetDialog dialog = new BottomSheetDialog(requireContext());
        View content = LayoutInflater.from(requireContext())
                .inflate(R.layout.sheet_choose_playlist, null);
        dialog.setContentView(content);

        RecyclerView list = content.findViewById(R.id.chooseList);
        list.setLayoutManager(new LinearLayoutManager(getContext()));
        List<String> names = store.playlistNames();
        list.setAdapter(new SimpleTextAdapter(names, position -> {
            String name = names.get(position);
            if (t != null) {
                store.addToPlaylist(name, t.id);
                Toast.makeText(getContext(), "Добавлено в «" + name + "»",
                        Toast.LENGTH_SHORT).show();
            }
            dialog.dismiss();
        }));

        content.findViewById(R.id.chooseNew).setOnClickListener(v -> {
            dialog.dismiss();
            new NewPlaylistSheet(requireContext(), name -> {
                store.createPlaylist(name);
                if (t != null) store.addToPlaylist(name.trim(), t.id);
                Toast.makeText(getContext(), "Добавлено в «" + name.trim() + "»",
                        Toast.LENGTH_SHORT).show();
            }).show();
        });
        dialog.show();
    }

    /** Очередь воспроизведения из контроллера, текущий трек подсвечен. */
    private void showQueue() {
        if (controller == null) return;
        BottomSheetDialog dialog = new BottomSheetDialog(requireContext());
        View content = LayoutInflater.from(requireContext())
                .inflate(R.layout.sheet_queue, null);
        dialog.setContentView(content);

        RecyclerView list = content.findViewById(R.id.queueList);
        list.setLayoutManager(new LinearLayoutManager(getContext()));
        int count = controller.getMediaItemCount();
        int current = controller.getCurrentMediaItemIndex();
        List<String> titles = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            MediaItem item = controller.getMediaItemAt(i);
            MediaMetadata md = item.mediaMetadata;
            String name = md.title == null ? "Без названия" : md.title.toString();
            String sub = md.artist == null ? "" : md.artist.toString();
            titles.add(name + (sub.isEmpty() ? "" : "\n" + sub));
        }
        list.setAdapter(new QueueAdapter(titles, current, position -> {
            // Выбор другого трека в очереди; текущий не перезапускаем.
            if (position != controller.getCurrentMediaItemIndex()) {
                controller.seekToDefaultPosition(position);
                controller.prepare();
            }
            if (!controller.isPlaying()) controller.play();
            refreshTrack();
            dialog.dismiss();
        }));
        dialog.show();
    }

    // --- жизненный цикл ---

    @Override
    public void onStart() {
        super.onStart();
        // После пересоздания Activity контроллер мог подключиться позже: берём его снова.
        if (root != null && getActivity() instanceof MainActivity) {
            MediaController fresh = ((MainActivity) getActivity()).player();
            if (fresh != null && fresh != controller) {
                controller = fresh;
                refreshTrack();
                refreshFavorite();
                updateProgress();
            }
            if (ticker != null) ticker.start();
        }
    }

    @Override
    public void onStop() {
        super.onStop();
        if (ticker != null) ticker.stop();
    }
}
