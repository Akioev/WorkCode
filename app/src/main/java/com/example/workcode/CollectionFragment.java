package com.example.workcode;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.button.MaterialButton;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Вкладка «Коллекция»: плейлисты, альбомы и исполнители с двумя режимами вида. */
public class CollectionFragment extends Fragment {

    private static final int FILTER_PLAYLISTS = 0;
    private static final int FILTER_ALBUMS = 1;
    private static final int FILTER_ARTISTS = 2;

    private LibraryStore store;
    private List<Track> tracks = new ArrayList<>();
    private CollectionAdapter adapter;
    private RecyclerView list;
    private View emptyState;
    private TextView filterPlaylists;
    private TextView filterAlbums;
    private TextView filterArtists;
    private ImageButton toggleView;
    private TextView emptyText;
    private TextView emptyAction;

    private final List<CollectionItem> items = new ArrayList<>();
    /** Для каждого элемента: плейлист, альбом или исполнитель и его треки. */
    private final List<List<Track>> itemTracks = new ArrayList<>();
    private int filter = FILTER_PLAYLISTS;
    private boolean listMode;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup parent,
                             @Nullable Bundle savedInstanceState) {
        View root = inflater.inflate(R.layout.fragment_collection, parent, false);
        list = root.findViewById(R.id.collectionList);
        emptyState = root.findViewById(R.id.emptyState);
        emptyText = root.findViewById(R.id.emptyText);
        emptyAction = root.findViewById(R.id.emptyAction);
        filterPlaylists = root.findViewById(R.id.collectionFilterPlaylists);
        filterAlbums = root.findViewById(R.id.collectionFilterAlbums);
        filterArtists = root.findViewById(R.id.collectionFilterArtists);
        toggleView = root.findViewById(R.id.toggleView);

        adapter = new CollectionAdapter(this::onOpen, this::onMenu, this::onFavorites);

        filterPlaylists.setOnClickListener(v -> setFilter(FILTER_PLAYLISTS));
        filterAlbums.setOnClickListener(v -> setFilter(FILTER_ALBUMS));
        filterArtists.setOnClickListener(v -> setFilter(FILTER_ARTISTS));
        toggleView.setOnClickListener(v -> toggleViewMode());
        root.findViewById(R.id.emptyAction).setOnClickListener(v -> openNewPlaylistSheet());
        root.findViewById(R.id.addPlaylist).setOnClickListener(v -> openNewPlaylistSheet());

        rebuild();
        return root;
    }

    private int dp(int value) {
        return Math.round(getResources().getDisplayMetrics().density * value);
    }

    @Override
    public void onResume() {
        super.onResume();
        // Данные могли измениться, пока вкладка была скрыта.
        rebuild();
    }

    void setData(LibraryStore store, List<Track> tracks) {
        this.store = store;
        this.tracks = tracks == null ? new ArrayList<>() : tracks;
        if (this.store != null && adapter != null && !built) {
            // Сохранённые вид и фильтр применяем один раз при открытии вкладки.
            listMode = store.collectionListMode();
            filter = store.collectionFilter();
            built = true;
        }
        rebuild();
    }

    private boolean built;

    /** Публичное обновление для MainActivity и тестов. */
    void refreshCollection() {
        rebuild();
    }

    private void setFilter(int newFilter) {
        filter = newFilter;
        if (store != null) store.setCollectionFilter(newFilter);
        rebuild();
    }

    private void toggleViewMode() {
        listMode = !listMode;
        if (store != null) store.setCollectionListMode(listMode);
        rebuild();
    }

    private Track find(long id) {
        for (Track t : tracks) {
            if (t.id == id) return t;
        }
        // Онлайн-трека нет в медиатеке: берём сохранённые метаданные.
        return store == null ? null : store.cachedTrack(id);
    }    private LibraryStore storeOrContext() {
        if (store != null) return store;
        if (getActivity() instanceof MainActivity) {
            // Хранилище могло ещё не прийти через setData: берём его у Activity.
            store = ((MainActivity) getActivity()).store();
        }
        return store;
    }

    private void rebuild() {
        if (adapter == null) return;
        storeOrContext();
        items.clear();
        itemTracks.clear();

        styleChip(filterPlaylists, filter == FILTER_PLAYLISTS);
        styleChip(filterAlbums, filter == FILTER_ALBUMS);
        styleChip(filterArtists, filter == FILTER_ARTISTS);
        toggleView.setImageResource(listMode
                ? R.drawable.ic_view_list : R.drawable.ic_view_grid);

        if (store != null && filter == FILTER_PLAYLISTS) {
            addHeader("ПЛЕЙЛИСТЫ");
            items.add(CollectionItem.favorites(store.favorites().size()));
            itemTracks.add(new ArrayList<>());
            for (Map.Entry<String, List<Long>> entry : store.allPlaylists().entrySet()) {
                List<Track> playable = new ArrayList<>();
                for (Long id : entry.getValue()) {
                    Track t = find(id);
                    if (t != null) playable.add(t);
                }
                Track first = playable.isEmpty() ? null : playable.get(0);
                items.add(CollectionItem.card(CollectionItem.KIND_PLAYLIST, entry.getKey(),
                        playable.size() + " " + PlaylistFragment.countWord(playable.size()),
                        first, playable.size()));
                itemTracks.add(playable);
            }
        } else if (filter == FILTER_ALBUMS) {
            addHeader("АЛЬБОМЫ");
            for (TrackGroups.Album album : TrackGroups.albums(tracks)) {
                items.add(CollectionItem.card(CollectionItem.KIND_ALBUM, album.name,
                        album.artist + " · " + album.tracks.size() + " "
                                + PlaylistFragment.countWord(album.tracks.size()),
                        album.tracks.get(0), album.tracks.size()));
                itemTracks.add(album.tracks);
            }
        } else if (filter == FILTER_ARTISTS) {
            addHeader("ИСПОЛНИТЕЛИ");
            for (TrackGroups.Artist artist : TrackGroups.artists(tracks)) {
                items.add(CollectionItem.card(CollectionItem.KIND_ARTIST, artist.name,
                        artist.tracks.size() + " "
                                + PlaylistFragment.countWord(artist.tracks.size()),
                        artist.tracks.get(0), artist.tracks.size()));
                itemTracks.add(artist.tracks);
            }
        }

        // Раскладка: сетка 2 колонки или компактный список.
        if (listMode) {
            list.setLayoutManager(new LinearLayoutManager(requireContext()));
        } else {
            GridLayoutManager grid = new GridLayoutManager(requireContext(), 2);
            // Вынесено в отдельный класс: анонимный SpanSizeLookup ломает dexing.
            grid.setSpanSizeLookup(new CollectionSpanLookup(adapter));
            list.setLayoutManager(grid);
        }

        // «Избранное» есть всегда, поэтому в «Плейлистах» пустое состояние
        // допустимо только когда вообще нечего показать.
        boolean hasRows;
        if (filter == FILTER_PLAYLISTS) {
            hasRows = store != null;
        } else {
            hasRows = items.size() > 1;
        }
        emptyState.setVisibility(hasRows ? View.GONE : View.VISIBLE);
        list.setVisibility(hasRows ? View.VISIBLE : View.GONE);
        if (!hasRows) {
            emptyText.setText(filter == FILTER_PLAYLISTS
                    ? "Плейлистов пока нет" : "Ничего не найдено");
            emptyAction.setVisibility(filter == FILTER_PLAYLISTS ? View.VISIBLE : View.GONE);
        }

        adapter.setItems(items, listMode);
        adapter.notifyDataSetChanged();
        // Список гарантированно виден и имеет менеджер раскладки.
        if (list.getLayoutManager() == null) {
            list.setLayoutManager(new GridLayoutManager(requireContext(), 2));
        }
        if (list.getAdapter() == null) list.setAdapter(adapter);
    }

    private void styleChip(TextView chip, boolean active) {
        chip.setBackgroundResource(active
                ? R.drawable.chip_bg_active : R.drawable.chip_bg_inactive);
        chip.setTextColor(getResources().getColor(
                active ? R.color.on_primary : R.color.text_chip_inactive, null));
        chip.setTypeface(active
                ? android.graphics.Typeface.DEFAULT_BOLD
                : android.graphics.Typeface.DEFAULT);
    }

    private void addHeader(String title) {
        items.add(CollectionItem.header(title));
        itemTracks.add(new ArrayList<>());
    }

    // --- действия ---

    private void onFavorites(int position) {
        requireActivity().getSupportFragmentManager()
                .beginTransaction()
                .replace(R.id.content, PlaylistFragment.newFavorites())
                .addToBackStack(null)
                .commit();
    }

    private void onOpen(int position) {
        if (position < 0 || position >= items.size()) return;
        CollectionItem item = items.get(position);
        List<Track> list = itemTracks.get(position);
        if (item.kind == CollectionItem.KIND_PLAYLIST && item.type == CollectionItem.TYPE_CARD) {
            openPlaylist(item.title);
        } else if (item.kind == CollectionItem.KIND_ALBUM) {
            openReadOnly(item.title, list);
        } else if (item.kind == CollectionItem.KIND_ARTIST) {
            openReadOnly(item.title, list);
        }
    }

    private void onMenu(int position) {
        if (position < 0 || position >= items.size()) return;
        CollectionItem item = items.get(position);
        if (item.type == CollectionItem.TYPE_CARD
                && item.kind == CollectionItem.KIND_PLAYLIST) {
            showPlaylistActions(item.title);
        }
    }

    private void openPlaylist(String name) {
        requireActivity().getSupportFragmentManager()
                .beginTransaction()
                .replace(R.id.content, PlaylistFragment.newInstance(name))
                .addToBackStack(null)
                .commit();
    }

    private void openReadOnly(String title, List<Track> list) {
        requireActivity().getSupportFragmentManager()
                .beginTransaction()
                .replace(R.id.content, PlaylistFragment.newReadOnly(title, list))
                .addToBackStack(null)
                .commit();
    }

    /** Действия с плейлистом в тёмной шторке: сейчас удаление. */
    private void showPlaylistActions(String name) {
        if (store == null) return;
        BottomSheetDialog sheet = new BottomSheetDialog(requireContext());
        View content = LayoutInflater.from(requireContext())
                .inflate(R.layout.sheet_playlist_actions, null);
        sheet.setContentView(content);

        List<Long> ids = store.playlistTracks(name);
        TextView title = content.findViewById(R.id.sheetPlaylistName);
        TextView count = content.findViewById(R.id.sheetPlaylistCount);
        List<Track> playable = new ArrayList<>();
        if (ids != null) {
            for (Long id : ids) {
                Track t = find(id);
                if (t != null) playable.add(t);
            }
        }
        title.setText(name);
        count.setText(playable.size() + " " + PlaylistFragment.countWord(playable.size()));

        content.findViewById(R.id.deletePlaylist).setOnClickListener(v -> {
            sheet.dismiss();
            store.deletePlaylist(name);
            // Если удалён последний плейлист, вернётся пустое состояние.
            rebuild();
            Toast.makeText(getContext(), "Плейлист удалён", Toast.LENGTH_SHORT).show();
        });
        sheet.show();
    }

    /** Нижний лист создания плейлиста. */
    private void openNewPlaylistSheet() {
        if (store == null) return;
        BottomSheetDialog sheet = new BottomSheetDialog(requireContext());
        View content = LayoutInflater.from(requireContext())
                .inflate(R.layout.sheet_new_playlist, null);
        sheet.setContentView(content);

        EditText input = content.findViewById(R.id.playlistName);
        MaterialButton cancel = content.findViewById(R.id.cancel);
        MaterialButton create = content.findViewById(R.id.create);

        final Runnable submit = () -> {
            String name = input.getText() == null ? "" : input.getText().toString().trim();
            if (name.isEmpty()) {
                input.setError("Введите название");
                return;
            }
            store.createPlaylist(name);
            // Новый плейлист должен быть виден сразу: переключаемся на «Плейлисты».
            filter = FILTER_PLAYLISTS;
            store.setCollectionFilter(filter);
            sheet.dismiss();
            rebuild();
            Toast.makeText(getContext(), "Плейлист создан", Toast.LENGTH_SHORT).show();
        };

        create.setOnClickListener(v -> submit.run());
        cancel.setOnClickListener(v -> sheet.dismiss());
        input.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                submit.run();
                return true;
            }
            return false;
        });

        input.requestFocus();
        sheet.show();
        if (sheet.getWindow() != null) {
            sheet.getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
        }
        input.post(input::requestFocus);
    }
}
