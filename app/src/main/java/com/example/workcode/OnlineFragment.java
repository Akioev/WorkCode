package com.example.workcode;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Вкладка «Онлайн»: приоритет источников — YouTube Music, затем VK Музыка,
 * иначе каталог Internet Archive с бесконечной подгрузкой.
 */
public class OnlineFragment extends Fragment implements ServicesListener {

    private static final int VK_PAGE = 50;
    private static final int GENRE_OFFSET = 100;

    private final OnlineProvider provider = new OnlineProvider();
    private final List<Track> tracks = new ArrayList<>();
    private final Set<String> seen = new HashSet<>();
    private TrackAdapter adapter;
    private View empty;
    private TextView emptyText;
    private View loading;
    private View loadingMore;
    private OnlineCallback callback;
    private String query = "";
    private RecyclerView list;
    private TextView toast;

    private VkAuthStore vk;
    private VkMusicProvider vkProvider;
    private View vkChipScroll;
    private LinearLayout vkChipRow;
    private RecyclerView vkPlaylistsView;
    private VkPlaylistAdapter vkPlaylistAdapter;
    private final List<TextView> vkChips = new ArrayList<>();
    private int vkMode = VkOnlineMode.MY_AUDIO;
    private int vkOffset;
    private boolean vkLoading;
    private boolean vkExhausted;

    private YtAuthStore yt;
    private YtMusicProvider ytProvider;
    private View ytChipScroll;
    private LinearLayout ytChipRow;
    private final List<TextView> ytChips = new ArrayList<>();
    private int ytMode = YtOnlineMode.CHARTS;
    private boolean ytLoading;
    private String ytQuery = "";

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup parent,
                             @Nullable Bundle savedInstanceState) {
        View root = inflater.inflate(R.layout.fragment_online, parent, false);
        EditText input = root.findViewById(R.id.searchInput);
        input.setHint("Поиск в онлайн-каталоге");

        empty = root.findViewById(R.id.empty);
        emptyText = root.findViewById(R.id.emptyText);
        loading = root.findViewById(R.id.loading);
        loadingMore = root.findViewById(R.id.loadingMore);
        toast = root.findViewById(R.id.toast);
        list = root.findViewById(R.id.list);
        ytChipScroll = root.findViewById(R.id.ytChipScroll);
        ytChipRow = root.findViewById(R.id.ytChipRow);
        vkChipScroll = root.findViewById(R.id.vkChipScroll);
        vkChipRow = root.findViewById(R.id.vkChipRow);
        vkPlaylistsView = root.findViewById(R.id.vkPlaylists);

        vk = new VkAuthStore(requireContext());
        vkProvider = new VkMusicProvider(vk);
        yt = new YtAuthStore(requireContext());
        ytProvider = new YtMusicProvider(yt);
        vkPlaylistAdapter = new VkPlaylistAdapter(this::openVkPlaylistFeed);
        vkPlaylistsView.setLayoutManager(new GridLayoutManager(getContext(), 2));
        vkPlaylistsView.setAdapter(vkPlaylistAdapter);

        new SearchBarController(root, () -> {
            input.setText("");
            load("");
        });

        adapter = new TrackAdapter(tracks, position -> {
            if (getActivity() instanceof MainActivity) {
                ((MainActivity) getActivity()).playTracks(tracks, position);
            }
        }, this);
        LinearLayoutManager layoutManager = new LinearLayoutManager(getContext());
        list.setLayoutManager(layoutManager);
        list.setAdapter(adapter);

        list.addOnScrollListener(new EndlessScroll(layoutManager, () -> {
            if (ytChipScroll.getVisibility() == View.VISIBLE) return;
            if (vkChipScroll.getVisibility() == View.VISIBLE) {
                loadMoreVk();
            } else if (callback != null) {
                callback.loadMore();
            }
        }));

        buildVkChips();
        buildYtChips();
        root.findViewById(R.id.retry).setOnClickListener(v -> load(query));
        input.setOnEditorActionListener((v, actionId, event) -> {
            load(input.getText().toString());
            return true;
        });
        load("");
        return root;
    }

    @Override
    public void onResume() {
        super.onResume();
        refreshSources();
    }

    @Override
    public void onVkSessionChanged() {
        refreshSources();
    }

    /** Переключает экран между режимами YouTube Music, VK и обычным каталогом. */
    private void refreshSources() {
        if (ytChipScroll == null) return;
        int source = OnlineSources.current(requireContext());
        boolean youtube = source == OnlineSources.YOUTUBE;
        boolean vkOn = !youtube && vk.isConnected();

        // Чипы YT видны всегда, когда источник включён, независимо от загрузки и ошибок.
        ytChipScroll.setVisibility(youtube ? View.VISIBLE : View.GONE);
        vkChipScroll.setVisibility(vkOn ? View.VISIBLE : View.GONE);

        if (youtube) {
            vkPlaylistsView.setVisibility(View.GONE);
            list.setVisibility(View.VISIBLE);
            styleYtChips();
            loadYtMode(ytMode);
            return;
        }
        if (!vkOn) {
            vkPlaylistsView.setVisibility(View.GONE);
            list.setVisibility(View.VISIBLE);
            load("");
            return;
        }
        selectVkMode(vkMode);
    }

    // --- YouTube Music ---

    private void buildYtChips() {
        ytChipRow.removeAllViews();
        ytChips.clear();
        if (yt != null && yt.isSignedIn()) {
            addYtChip("Мне нравится", YtOnlineMode.LIKED);
        }
        addYtChip("Чарты", YtOnlineMode.CHARTS);
        for (int i = 0; i < YtOnlineMode.GENRE_LABELS.length; i++) {
            addYtChip(YtOnlineMode.GENRE_LABELS[i], GENRE_OFFSET + i);
        }
        styleYtChips();
    }

    private void addYtChip(String label, int tag) {
        TextView chip = new TextView(requireContext());
        chip.setText(label);
        chip.setTextSize(13f);
        chip.setPadding(dp(14), dp(7), dp(14), dp(7));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        if (!ytChips.isEmpty()) lp.setMarginStart(dp(8));
        chip.setLayoutParams(lp);
        chip.setTag(tag);
        chip.setOnClickListener(v -> onYtChip(tag));
        ytChipRow.addView(chip);
        ytChips.add(chip);
    }

    private void onYtChip(int tag) {
        if (tag >= GENRE_OFFSET) {
            ytMode = YtOnlineMode.SEARCH;
            ytQuery = YtOnlineMode.GENRE_QUERIES[tag - GENRE_OFFSET];
        } else {
            ytMode = tag;
            ytQuery = "";
        }
        styleYtChips();
        loadYtMode(ytMode);
    }

    private void styleYtChips() {
        for (TextView chip : ytChips) {
            int tag = chip.getTag() instanceof Integer ? (Integer) chip.getTag() : -1;
            boolean on = tag < GENRE_OFFSET && ytMode == tag;
            chip.setBackgroundResource(on
                    ? R.drawable.chip_bg_active : R.drawable.chip_bg_inactive);
            chip.setTextColor(getResources().getColor(
                    on ? R.color.on_primary : R.color.text_chip_inactive, null));
            chip.setTypeface(on
                    ? android.graphics.Typeface.DEFAULT_BOLD
                    : android.graphics.Typeface.DEFAULT);
        }
    }

    /** Загружает выбранный режим YT в список треков. */
    private void loadYtMode(int mode) {
        if (ytLoading) return;
        ytLoading = true;
        tracks.clear();
        seen.clear();
        adapter.notifyDataSetChanged();
        empty.setVisibility(View.GONE);
        loading.setVisibility(View.VISIBLE);
        loadingMore.setVisibility(View.GONE);
        YtOnlineResult result = new YtOnlineResult(this, mode);
        if (mode == YtOnlineMode.LIKED) {
            ytProvider.getLikedTracks(result);
        } else if (mode == YtOnlineMode.SEARCH) {
            ytProvider.searchSongs(ytQuery, result);
        } else {
            ytProvider.getPopularTracks(result);
        }
    }

    /** Страница YouTube Music пришла: треки кэшируются для избранного и плейлистов. */
    void onYtTracks(int mode, List<Track> page) {
        if (!isAdded() || mode != ytMode) return;
        ytLoading = false;
        loading.setVisibility(View.GONE);
        if (page == null || page.isEmpty()) {
            if (tracks.isEmpty()) showEmpty("YouTube Music ничего не нашёл");
            return;
        }
        LibraryStore store = store();
        for (Track t : page) {
            if (!seen.add(t.data)) continue;
            if (store != null) store.cacheTrack(t);
            tracks.add(t);
        }
        adapter.notifyDataSetChanged();
        empty.setVisibility(View.GONE);
    }

    void onYtError(int mode, String message) {
        if (!isAdded() || mode != ytMode) return;
        ytLoading = false;
        loading.setVisibility(View.GONE);
        // Реальная причина ошибки видна над кнопкой «Повторить».
        if (tracks.isEmpty()) showEmpty(message);
        else showMessage(message);
    }

    // --- VK Музыка ---

    private void buildVkChips() {
        vkChipRow.removeAllViews();
        vkChips.clear();
        for (int i = 0; i < VkOnlineMode.LABELS.length; i++) {
            TextView chip = new TextView(requireContext());
            chip.setText(VkOnlineMode.LABELS[i]);
            chip.setTextSize(13f);
            chip.setPadding(dp(14), dp(7), dp(14), dp(7));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            if (i > 0) lp.setMarginStart(dp(8));
            chip.setLayoutParams(lp);
            final int mode = i;
            chip.setOnClickListener(v -> selectVkMode(mode));
            vkChipRow.addView(chip);
            vkChips.add(chip);
        }
        styleVkChips();
    }

    private void styleVkChips() {
        for (int i = 0; i < vkChips.size(); i++) {
            TextView chip = vkChips.get(i);
            boolean on = i == vkMode;
            chip.setBackgroundResource(on
                    ? R.drawable.chip_bg_active : R.drawable.chip_bg_inactive);
            chip.setTextColor(getResources().getColor(
                    on ? R.color.on_primary : R.color.text_chip_inactive, null));
            chip.setTypeface(on
                    ? android.graphics.Typeface.DEFAULT_BOLD
                    : android.graphics.Typeface.DEFAULT);
        }
    }

    private void selectVkMode(int mode) {
        vkMode = mode;
        styleVkChips();
        if (mode == VkOnlineMode.PLAYLISTS) {
            showVkPlaylists();
            return;
        }
        vkPlaylistsView.setVisibility(View.GONE);
        list.setVisibility(View.VISIBLE);
        tracks.clear();
        seen.clear();
        adapter.notifyDataSetChanged();
        vkOffset = 0;
        vkExhausted = false;
        vkLoading = false;
        empty.setVisibility(View.GONE);
        loadVkPage();
    }

    private void loadVkPage() {
        if (vkLoading || vkExhausted) return;
        vkLoading = true;
        loading.setVisibility(vkOffset == 0 ? View.VISIBLE : View.GONE);
        loadingMore.setVisibility(vkOffset > 0 ? View.VISIBLE : View.GONE);
        VkOnlineCallback result = new VkOnlineCallback(this, vkMode, vkOffset, VK_PAGE);
        if (vkMode == VkOnlineMode.RECOMMENDATIONS) {
            vkProvider.getRecommendations(VK_PAGE, result);
        } else {
            vkProvider.getMyAudio(vkOffset, VK_PAGE, result);
        }
    }

    private void loadMoreVk() {
        if (vkMode == VkOnlineMode.PLAYLISTS) return;
        if (vkMode == VkOnlineMode.SEARCH) {
            if (vkLoading || vkExhausted) return;
            vkLoading = true;
            loadingMore.setVisibility(View.VISIBLE);
            vkProvider.searchAudio(query, vkOffset, VK_PAGE,
                    new VkOnlineCallback(this, VkOnlineMode.SEARCH, vkOffset, VK_PAGE));
            return;
        }
        loadVkPage();
    }

    void onVkPage(int mode, int offset, int count, List<Track> page) {
        if (!isAdded() || mode != vkMode) return;
        vkLoading = false;
        loading.setVisibility(View.GONE);
        loadingMore.setVisibility(View.GONE);
        if (page == null || page.isEmpty()) {
            vkExhausted = true;
            if (tracks.isEmpty()) showEmpty("Здесь пока пусто");
            return;
        }
        vkOffset = offset + count;
        LibraryStore store = store();
        for (Track t : page) {
            if (!seen.add(t.data)) continue;
            if (store != null) store.cacheTrack(t);
            tracks.add(t);
        }
        adapter.notifyDataSetChanged();
        empty.setVisibility(View.GONE);
    }

    void onVkError(int mode, int offset, String message) {
        if (!isAdded() || mode != vkMode) return;
        vkLoading = false;
        loading.setVisibility(View.GONE);
        loadingMore.setVisibility(View.GONE);
        if (tracks.isEmpty()) showEmpty(message);
        else showMessage(message);
    }

    private void showVkPlaylists() {
        list.setVisibility(View.GONE);
        empty.setVisibility(View.GONE);
        vkPlaylistsView.setVisibility(View.VISIBLE);
        vkPlaylistAdapter.setItems(new ArrayList<>());
        vkProvider.getPlaylists(new VkPlaylistsResult(this));
    }

    void onVkPlaylists(List<VkPlaylist> playlists) {
        if (!isAdded()) return;
        vkPlaylistAdapter.setItems(playlists);
        if (playlists == null || playlists.isEmpty()) {
            vkPlaylistsView.setVisibility(View.GONE);
            showEmpty("Плейлистов не нашлось");
        }
    }

    void onVkPlaylistsError(String message) {
        if (!isAdded()) return;
        vkPlaylistsView.setVisibility(View.GONE);
        showEmpty(message);
    }

    private void openVkPlaylistFeed(VkPlaylist playlist) {
        if (playlist == null) return;
        Toast.makeText(requireContext(), "Загружаю «" + playlist.title + "»…",
                Toast.LENGTH_SHORT).show();
        vkProvider.getPlaylistTracks(playlist.ownerId, playlist.playlistId, playlist.accessKey,
                new VkPlaylistTracksResult(this, playlist));
    }

    void openVkPlaylist(VkPlaylist playlist, List<Track> list) {
        if (!isAdded()) return;
        LibraryStore store = store();
        if (store != null) {
            for (Track t : list) store.cacheTrack(t);
        }
        requireActivity().getSupportFragmentManager()
                .beginTransaction()
                .replace(R.id.content, PlaylistFragment.newReadOnly(playlist.title, list))
                .addToBackStack(null)
                .commit();
    }

    // --- общее ---

    void showMessage(String message) {
        if (toast == null || !isAdded()) return;
        toast.setText(message == null || message.isEmpty() ? "Ошибка онлайн-источника" : message);
        toast.setVisibility(View.VISIBLE);
        toast.postDelayed(() -> toast.setVisibility(View.GONE), 2200);
    }

    private LibraryStore store() {
        if (getActivity() instanceof MainActivity) return ((MainActivity) getActivity()).store();
        return null;
    }

    private int dp(int value) {
        return Math.round(getResources().getDisplayMetrics().density * value);
    }

    /** Строка поиска и «Повторить»: поиск в активном источнике. */
    private void load(String newQuery) {
        query = newQuery == null ? "" : newQuery;
        tracks.clear();
        seen.clear();
        adapter.notifyDataSetChanged();
        empty.setVisibility(View.GONE);
        loading.setVisibility(View.VISIBLE);
        loadingMore.setVisibility(View.GONE);

        int source = OnlineSources.current(requireContext());
        if (source == OnlineSources.YOUTUBE) {
            ytMode = YtOnlineMode.SEARCH;
            ytQuery = query;
            ytLoading = false;
            loadYtMode(YtOnlineMode.SEARCH);
            return;
        }
        if (source == OnlineSources.VK) {
            vkOffset = 0;
            vkExhausted = false;
            vkLoading = false;
            vkProvider.searchAudio(query, 0, VK_PAGE,
                    new VkOnlineCallback(this, VkOnlineMode.SEARCH, 0, VK_PAGE));
            return;
        }
        callback = new OnlineCallback(tracks, adapter, empty, emptyText, toast,
                new Prefs(requireContext()), provider, query, seen, loading, loadingMore);
        callback.restart();
        provider.fetchPage(query, 1, seen, callback);
    }

    private void showEmpty(String message) {
        empty.setVisibility(View.VISIBLE);
        if (emptyText != null) emptyText.setText(message == null ? "" : message);
    }
}
