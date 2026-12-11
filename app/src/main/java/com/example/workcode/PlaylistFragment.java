package com.example.workcode;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.button.MaterialButton;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/** Полноценный экран плейлиста: обложка, счётчик, действия и список треков. */
public class PlaylistFragment extends Fragment {

    private static final String ARG_NAME = "playlist_name";
    private static final String ARG_FAVORITES = "is_favorites";
    private static final String ARG_READ_ONLY = "read_only";
    private static final String ARG_TITLE = "title";

    private String playlistName;
    private boolean favoritesMode;
    /** Альбом или исполнитель: только просмотр и воспроизведение. */
    private boolean readOnly;
    private final List<Track> readOnlyTracks = new ArrayList<>();
    private LibraryStore store;
    private List<Track> library = new ArrayList<>();
    private final List<Track> playlistTracks = new ArrayList<>();

    private PlaylistTrackAdapter adapter;
    private RecyclerView list;
    private View empty;
    private ImageView emptyIcon;
    private TextView emptyText;
    private View emptyAction;
    private LinearLayout actions;
    private TextView title;
    private TextView subtitle;
    private ImageView cover;
    private ImageView coverPlaceholder;
    private View coverCard;

    static PlaylistFragment newInstance(String name) {
        PlaylistFragment fragment = new PlaylistFragment();
        Bundle args = new Bundle();
        args.putString(ARG_NAME, name);
        fragment.setArguments(args);
        return fragment;
    }

    /** Режим «Избранного»: без удаления/переименования, список из LibraryStore. */
    static PlaylistFragment newFavorites() {
        PlaylistFragment fragment = new PlaylistFragment();
        Bundle args = new Bundle();
        args.putBoolean(ARG_FAVORITES, true);
        fragment.setArguments(args);
        return fragment;
    }

    /** Режим просмотра альбома или исполнителя: заголовок и готовый список треков. */
    static PlaylistFragment newReadOnly(String title, List<Track> tracks) {
        PlaylistFragment fragment = new PlaylistFragment();
        Bundle args = new Bundle();
        args.putBoolean(ARG_READ_ONLY, true);
        args.putString(ARG_TITLE, title);
        args.putLongArray(ARG_NAME, idsOf(tracks));
        fragment.setArguments(args);
        return fragment;
    }

    private static long[] idsOf(List<Track> tracks) {
        if (tracks == null) return new long[0];
        long[] ids = new long[tracks.size()];
        for (int i = 0; i < tracks.size(); i++) ids[i] = tracks.get(i).id;
        return ids;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup parent,
                             @Nullable Bundle savedInstanceState) {
        View root = inflater.inflate(R.layout.fragment_playlist, parent, false);
        Bundle args = getArguments();
        favoritesMode = args != null && args.getBoolean(ARG_FAVORITES, false);
        readOnly = args != null && args.getBoolean(ARG_READ_ONLY, false);
        if (readOnly) {
            playlistName = args.getString(ARG_TITLE, "");
            long[] ids = args.getLongArray(ARG_NAME);
            if (ids != null) {
                for (long id : ids) {
                    Track t = findInLibrary(id);
                    if (t != null) readOnlyTracks.add(t);
                }
            }
        } else {
            playlistName = favoritesMode ? "Избранное"
                    : (args == null ? "" : args.getString(ARG_NAME, ""));
        }

        list = root.findViewById(R.id.trackList);
        empty = root.findViewById(R.id.playlistEmpty);
        emptyIcon = root.findViewById(R.id.emptyIcon);
        emptyText = root.findViewById(R.id.emptyText);
        emptyAction = root.findViewById(R.id.addTracksEmpty);
        actions = root.findViewById(R.id.playlistActions);
        title = root.findViewById(R.id.playlistTitle);
        subtitle = root.findViewById(R.id.playlistSubtitle);
        cover = root.findViewById(R.id.playlistCover);
        coverPlaceholder = root.findViewById(R.id.playlistCoverPlaceholder);
        coverCard = root.findViewById(R.id.playlistCoverCard);

        adapter = new PlaylistTrackAdapter(this::playFrom, this::showTrackActions);
        list.setLayoutManager(new LinearLayoutManager(getContext()));
        list.setAdapter(adapter);

        root.findViewById(R.id.back).setOnClickListener(v ->
                requireActivity().getSupportFragmentManager().popBackStack());
        ImageButton more = root.findViewById(R.id.more);
        more.setOnClickListener(v -> showPlaylistMenu());
        // В «Избранном», альбоме и исполнителе удалить или переименовать нельзя.
        more.setVisibility(favoritesMode || readOnly ? View.GONE : View.VISIBLE);
        root.findViewById(R.id.play).setOnClickListener(v -> playFrom(0));
        root.findViewById(R.id.shuffle).setOnClickListener(v -> shufflePlay());
        root.findViewById(R.id.addTracksEmpty).setOnClickListener(v -> openPickTracks());

        refresh();
        return root;
    }

    /** Свежие данные из хранилища: название, счётчик, обложка и список. */
    private void refresh() {
        if (getActivity() instanceof MainActivity) {
            MainActivity activity = (MainActivity) getActivity();
            store = activity.store();
            library = activity.tracks() == null ? new ArrayList<>() : activity.tracks();
        }
        if (title == null) return;
        title.setText(playlistName);

        playlistTracks.clear();
        if (readOnly) {
            playlistTracks.addAll(readOnlyTracks);
        } else if (store != null) {
            List<Long> ids = favoritesMode ? store.favorites() : store.playlistTracks(playlistName);
            for (Long id : ids) {
                Track t = find(id);
                if (t != null) playlistTracks.add(t);
            }
        }

        subtitle.setText(playlistTracks.size() + " " + countWord(playlistTracks.size()));
        adapter.setTracks(playlistTracks);
        boolean isEmpty = playlistTracks.isEmpty();
        empty.setVisibility(isEmpty ? View.VISIBLE : View.GONE);
        list.setVisibility(isEmpty ? View.GONE : View.VISIBLE);
        actions.setVisibility(isEmpty ? View.GONE : View.VISIBLE);
        if (emptyText != null) {
            emptyText.setText(favoritesMode
                    ? "В избранном пока нет треков" : "В плейлисте пока нет треков");
        }
        if (emptyIcon != null) {
            emptyIcon.setImageResource(favoritesMode ? R.drawable.ic_heart_dim : R.drawable.ic_note_dim);
        }
        if (emptyAction != null) {
            emptyAction.setVisibility(favoritesMode ? View.GONE : View.VISIBLE);
        }
        loadCover();
    }

    private Track find(long id) {
        Track t = findInLibrary(id);
        if (t != null) return t;
        // Онлайн-трека нет в медиатеке: берём сохранённые метаданные.
        return store == null ? null : store.cachedTrack(id);
    }

    private Track findInLibrary(long id) {
        for (Track t : library) {
            if (t.id == id) return t;
        }
        return null;
    }

    /** Склонение «трек / трека / треков». */
    static String countWord(int count) {
        int mod10 = count % 10;
        int mod100 = count % 100;
        if (mod10 == 1 && mod100 != 11) return "трек";
        if (mod10 >= 2 && mod10 <= 4 && (mod100 < 12 || mod100 > 14)) return "трека";
        return "треков";
    }

    /** Обложка первого трека или заглушка-нота (в «Избранном» — сердце). */
    private void loadCover() {
        if (cover == null) return;
        cover.setVisibility(View.GONE);
        coverPlaceholder.setVisibility(View.VISIBLE);
        if (favoritesMode) {
            // Тёмно-жёлтый фон и жёлтое сердце в шапке «Избранного».
            if (coverCard != null) coverCard.setBackgroundResource(R.drawable.favorites_header_bg);
            coverPlaceholder.setImageResource(R.drawable.ic_heart_big);
            return;
        }
        coverPlaceholder.setImageResource(R.drawable.ic_wave_small);
        if (playlistTracks.isEmpty()) return;
        Track first = playlistTracks.get(0);
        AlbumArt.loadAsync(requireContext(), first, bitmap -> {
            if (bitmap == null || cover == null) return;
            cover.setImageBitmap(bitmap);
            cover.setVisibility(View.VISIBLE);
            coverPlaceholder.setVisibility(View.GONE);
        });
    }

    /** Воспроизведение собственной очереди плейлиста с указанного места. */
    private void playFrom(int index) {
        if (playlistTracks.isEmpty() || !(getActivity() instanceof MainActivity)) return;
        rememberAsRecent();
        ((MainActivity) getActivity()).playTracks(playlistTracks,
                Math.max(0, Math.min(index, playlistTracks.size() - 1)));
    }

    /** Перемешать: случайный порядок копии очереди, старт с первого. */
    private void shufflePlay() {
        if (playlistTracks.isEmpty()) return;
        List<Track> shuffled = new ArrayList<>(playlistTracks);
        java.util.Collections.shuffle(shuffled);
        if (getActivity() instanceof MainActivity) {
            rememberAsRecent();
            ((MainActivity) getActivity()).playTracks(shuffled, 0);
        }
    }

    /** Отмечает плейлист как недавно прослушанный (кроме «Избранного» и read-only). */
    private void rememberAsRecent() {
        if (store == null || favoritesMode || readOnly) return;
        store.recordRecentPlaylist(playlistName);
    }

    // --- меню «три точки» в шапке ---

    private void showPlaylistMenu() {
        BottomSheetDialog sheet = new BottomSheetDialog(requireContext());
        View content = LayoutInflater.from(requireContext())
                .inflate(R.layout.sheet_playlist_menu, null);
        sheet.setContentView(content);
        ((TextView) content.findViewById(R.id.playlistSheetTitle)).setText(playlistName);

        content.findViewById(R.id.actionAdd).setOnClickListener(v -> {
            sheet.dismiss();
            openPickTracks();
        });
        content.findViewById(R.id.actionRename).setOnClickListener(v -> {
            sheet.dismiss();
            openRename();
        });
        content.findViewById(R.id.actionDelete).setOnClickListener(v -> {
            sheet.dismiss();
            if (store != null) store.deletePlaylist(playlistName);
            Toast.makeText(getContext(), "Плейлист удалён", Toast.LENGTH_SHORT).show();
            requireActivity().getSupportFragmentManager().popBackStack();
        });
        sheet.show();
    }

    // --- действия с треком ---

    private void showTrackActions(int index) {
        if (index < 0 || index >= playlistTracks.size()) return;
        Track track = playlistTracks.get(index);
        if (favoritesMode) {
            // В «Избранном» снятие лайка сразу убирает трек из списка.
            new TrackMenuSheet(this, track, track.title, track.artist, this::refresh).show();
            return;
        }
        BottomSheetDialog sheet = new BottomSheetDialog(requireContext());
        View content = LayoutInflater.from(requireContext())
                .inflate(R.layout.sheet_track_actions, null);
        sheet.setContentView(content);

        ((TextView) content.findViewById(R.id.sheetTrackTitle)).setText(track.title);
        ((TextView) content.findViewById(R.id.sheetTrackSubtitle)).setText(track.artist);
        content.findViewById(R.id.removeTrack).setOnClickListener(v -> {
            sheet.dismiss();
            if (store != null) store.removeFromPlaylist(playlistName, track.id);
            refresh();
            Toast.makeText(getContext(), "Трек убран из плейлиста", Toast.LENGTH_SHORT).show();
        });
        sheet.show();
    }

    // --- добавление треков ---

    /** Шторка выбора треков: изменения применяются сразу, «Готово» закрывает. */
    private void openPickTracks() {
        if (store == null) return;
        BottomSheetDialog sheet = new BottomSheetDialog(requireContext());
        View content = LayoutInflater.from(requireContext())
                .inflate(R.layout.sheet_pick_tracks, null);
        sheet.setContentView(content);

        EditText search = content.findViewById(R.id.trackSearch);
        RecyclerView pickList = content.findViewById(R.id.pickList);
        TextView pickEmpty = content.findViewById(R.id.pickEmpty);
        MaterialButton done = content.findViewById(R.id.pickDone);

        Set<Long> selected = new LinkedHashSet<>(
                favoritesMode ? store.favorites() : store.playlistTracks(playlistName));
        PickTrackAdapter pickAdapter = new PickTrackAdapter(selected, position -> {
            // Список выбора синхронизирован с хранилищем сразу после каждого тапа.
            syncPlaylist(selected);
            refresh();
        });
        pickList.setLayoutManager(new LinearLayoutManager(getContext()));
        pickList.setAdapter(pickAdapter);

        final List<Track> filtered = new ArrayList<>();
        final Runnable apply = () -> {
            String q = search.getText() == null
                    ? "" : search.getText().toString().trim().toLowerCase();
            filtered.clear();
            for (Track t : library) {
                if (q.isEmpty() || t.searchable().contains(q)) filtered.add(t);
            }
            pickAdapter.setTracks(filtered);
            pickEmpty.setVisibility(filtered.isEmpty() ? View.VISIBLE : View.GONE);
        };
        search.addTextChangedListener(new SimpleWatcher(apply));
        apply.run();

        done.setOnClickListener(v -> sheet.dismiss());
        sheet.show();
    }

    /** Приводит плейлист в хранилище к текущему выбору в шторке. */
    private void syncPlaylist(Set<Long> selected) {
        if (store == null) return;
        if (favoritesMode) {
            for (Long id : store.favorites()) {
                if (!selected.contains(id)) store.toggleFavorite(id);
            }
            for (Long id : selected) {
                if (!store.isFavorite(id)) store.toggleFavorite(id);
            }
            return;
        }
        List<Long> current = store.playlistTracks(playlistName);
        for (Long id : current) {
            if (!selected.contains(id)) store.removeFromPlaylist(playlistName, id);
        }
        for (Long id : selected) {
            store.addToPlaylist(playlistName, id);
        }
    }

    // --- переименование ---

    private void openRename() {
        if (store == null) return;
        BottomSheetDialog sheet = new BottomSheetDialog(requireContext());
        View content = LayoutInflater.from(requireContext())
                .inflate(R.layout.sheet_rename_playlist, null);
        sheet.setContentView(content);

        EditText input = content.findViewById(R.id.renameInput);
        input.setText(playlistName);
        input.setSelection(input.getText() == null ? 0 : input.getText().length());
        input.requestFocus();

        MaterialButton save = content.findViewById(R.id.renameSave);
        save.setOnClickListener(v -> {
            String name = input.getText() == null ? "" : input.getText().toString().trim();
            if (name.isEmpty()) {
                input.setError("Введите название");
                return;
            }
            store.renamePlaylist(playlistName, name);
            playlistName = name;
            sheet.dismiss();
            refresh();
        });
        content.findViewById(R.id.renameCancel).setOnClickListener(v -> sheet.dismiss());
        sheet.show();
        input.post(() -> {
            input.requestFocus();
            if (sheet.getWindow() != null) {
                sheet.getWindow().setSoftInputMode(
                        android.view.WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
            }
        });
    }
}
