package com.example.workcode;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;

/** Вкладка «Поиск»: история, обзор по жанрам, локальная медиатека и онлайн-каталог. */
public class SearchFragment extends Fragment {

    private static final int FILTER_ALL = 0;
    private static final int FILTER_LOCAL = 1;
    private static final int FILTER_ONLINE = 2;

    /** Задержка перед сетевым запросом, чтобы не спамить на каждую букву. */
    private static final long DEBOUNCE_MS = 380L;

    private final List<Track> local = new ArrayList<>();
    private final List<Track> online = new ArrayList<>();
    private final List<Track> filtered = new ArrayList<>();
    private final OnlineProvider provider = new OnlineProvider();
    private final Handler handler = new Handler(Looper.getMainLooper());

    private TrackAdapter adapter;
    private View empty;
    private TextView emptyText;
    private TextView sectionTitle;
    private TextView filterAll;
    private TextView filterLocal;
    private TextView filterOnline;
    private EditText input;
    private View overview;
    private View historyBlock;
    private LinearLayout historyRows;
    private LibraryStore store;
    private int filter = FILTER_ALL;
    /** Поколение запроса: ответ с устаревшим номером отбрасывается. */
    private int searchGeneration;
    /** Последний запрос, ушедший в онлайн-каталог. */
    private String onlineQuery = "";

    private final Runnable onlineSearch = this::runOnlineSearch;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View root = inflater.inflate(R.layout.fragment_search, container, false);
        input = root.findViewById(R.id.searchInput);
        input.setHint("Поиск по трекам и онлайн-каталогу");
        empty = root.findViewById(R.id.empty);
        emptyText = root.findViewById(R.id.emptyText);
        sectionTitle = root.findViewById(R.id.sectionTitle);
        filterAll = root.findViewById(R.id.filterAll);
        filterLocal = root.findViewById(R.id.filterLocal);
        filterOnline = root.findViewById(R.id.filterOnline);
        overview = root.findViewById(R.id.overview);
        historyBlock = root.findViewById(R.id.historyBlock);
        historyRows = root.findViewById(R.id.historyRows);

        if (getActivity() instanceof MainActivity) {
            store = ((MainActivity) getActivity()).store();
        }

        new SearchBarController(root, () -> {
            input.setText("");
            onQueryChanged("");
        });

        filterAll.setOnClickListener(v -> setFilter(FILTER_ALL));
        filterLocal.setOnClickListener(v -> setFilter(FILTER_LOCAL));
        filterOnline.setOnClickListener(v -> setFilter(FILTER_ONLINE));

        RecyclerView list = root.findViewById(R.id.list);
        adapter = new TrackAdapter(filtered, position -> {
            if (getActivity() instanceof MainActivity) {
                ((MainActivity) getActivity()).playTracks(filtered, position);
            }
        }, this);
        list.setLayoutManager(new LinearLayoutManager(getContext()));
        list.setAdapter(adapter);

        // Обзор по жанрам: сетка 2 колонки.
        RecyclerView genreGrid = root.findViewById(R.id.genreGrid);
        genreGrid.setLayoutManager(new GridLayoutManager(getContext(), 2));
        genreGrid.setAdapter(new GenreAdapter(this::onGenreClick));

        root.findViewById(R.id.historyClear).setOnClickListener(v -> {
            if (store != null) store.clearSearchHistory();
            renderHistory();
        });

        input.addTextChangedListener(new SearchWatcher(this::onQueryChanged));
        renderHistory();
        applyFilter("");
        return root;
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        // Отложенный запрос не должен ждать уничтоженного экрана.
        handler.removeCallbacks(onlineSearch);
        searchGeneration++;
    }

    void setTracks(List<Track> tracks) {
        local.clear();
        if (tracks != null) local.addAll(tracks);
        applyFilter(currentQuery());
    }

    /** Онлайн-результаты поиска, подгруженные в фоне. */
    void setOnlineTracks(List<Track> tracks) {
        online.clear();
        if (tracks != null) online.addAll(tracks);
        applyFilter(currentQuery());
    }

    /** Ответ онлайн-поиска; применяется только для актуального поколения. */
    void applyOnlineResult(int generation, List<Track> tracks) {
        if (generation != searchGeneration || !isAdded()) return;
        setOnlineTracks(tracks);
    }

    private String currentQuery() {
        if (input == null || input.getText() == null) return "";
        return input.getText().toString();
    }

    // --- история запросов ---

    /** Перерисовывает список недавних запросов (или прячет секцию). */
    private void renderHistory() {
        if (historyRows == null || store == null) return;
        List<String> history = store.getSearchHistory();
        historyBlock.setVisibility(history.isEmpty() ? View.GONE : View.VISIBLE);
        historyRows.removeAllViews();
        LayoutInflater inflater = LayoutInflater.from(requireContext());
        for (String query : history) {
            View row = inflater.inflate(R.layout.item_search_history, historyRows, false);
            ((TextView) row.findViewById(R.id.historyText)).setText(query);
            row.setOnClickListener(v -> {
                input.setText(query);
                input.setSelection(query.length());
                submitQuery(query);
            });
            ImageButton remove = row.findViewById(R.id.historyRemove);
            remove.setOnClickListener(v -> removeHistory(query));
            historyRows.addView(row);
        }
    }

    /** Убирает один запрос из истории и обновляет список. */
    private void removeHistory(String query) {
        if (store == null) return;
        List<String> history = store.getSearchHistory();
        store.clearSearchHistory();
        // Обратный проход сохраняет прежний порядок (новые сверху).
        for (int i = history.size() - 1; i >= 0; i--) {
            if (!history.get(i).equals(query)) store.addSearchQuery(history.get(i));
        }
        renderHistory();
    }

    /** Запрос отправлен: сохраняем в историю и запускаем поиск сразу. */
    private void submitQuery(String query) {
        if (store != null) store.addSearchQuery(query);
        handler.removeCallbacks(onlineSearch);
        onlineQuery = query.trim();
        searchGeneration++;
        fetchOnline(query.trim(), searchGeneration);
        applyFilter(query);
    }

    private void onGenreClick(int index) {
        String query = Genres.query(index);
        input.setText(query);
        input.setSelection(query.length());
        submitQuery(query);
    }

    // --- поиск ---

    /** Ввод изменился: обновляем список и планируем онлайн-поиск с задержкой. */
    private void onQueryChanged(String query) {
        applyFilter(query);
        handler.removeCallbacks(onlineSearch);
        String q = query == null ? "" : query.trim();
        if (q.isEmpty()) {
            // Очистка поля: отменяем отложенный запрос и устаревшие ответы.
            searchGeneration++;
            onlineQuery = "";
            setOnlineTracks(new ArrayList<>());
            return;
        }
        if (q.equals(onlineQuery)) return;
        handler.postDelayed(onlineSearch, DEBOUNCE_MS);
    }

    private void runOnlineSearch() {
        String q = currentQuery().trim();
        if (q.isEmpty()) return;
        onlineQuery = q;
        searchGeneration++;
        fetchOnline(q, searchGeneration);
    }

    /** Онлайн-поиск: YouTube Music, затем VK, иначе онлайн-каталог. */
    private void fetchOnline(String query, int generation) {
        if (getContext() != null) {
            int source = OnlineSources.current(requireContext());
            if (source == OnlineSources.YOUTUBE) {
                YtAuthStore yt = new YtAuthStore(requireContext());
                new YtMusicProvider(yt).searchSongs(query, new SearchYtResult(this, generation));
                return;
            }
            if (source == OnlineSources.VK) {
                VkAuthStore vk = new VkAuthStore(requireContext());
                new VkMusicProvider(vk).searchAudio(query, 0, 50,
                        new SearchVkResult(this, generation));
                return;
            }
        }
        provider.fetchPage(query, 1, new HashSet<>(),
                new SearchOnlineResult(this, generation));
    }

    private void setFilter(int newFilter) {
        filter = newFilter;
        applyFilter(currentQuery());
    }

    /** Жёлтая капсула у активного чипа, тёмная у неактивных. */
    private void styleChip(TextView chip, boolean active) {
        chip.setBackgroundResource(active
                ? R.drawable.chip_bg_active : R.drawable.chip_bg_inactive);
        chip.setTextColor(active
                ? getResources().getColor(R.color.on_primary, null)
                : getResources().getColor(R.color.text_chip_inactive, null));
        chip.setTypeface(active
                ? android.graphics.Typeface.DEFAULT_BOLD
                : android.graphics.Typeface.DEFAULT);
    }

    private void applyFilter(String query) {
        if (adapter == null) return;
        String q = query == null ? "" : query.trim().toLowerCase();
        boolean idle = q.isEmpty();

        styleChip(filterAll, filter == FILTER_ALL);
        styleChip(filterLocal, filter == FILTER_LOCAL);
        styleChip(filterOnline, filter == FILTER_ONLINE);

        filtered.clear();
        if (!idle) {
            if (filter != FILTER_ONLINE) {
                for (Track t : local) {
                    if (t.searchable().contains(q)) filtered.add(t);
                }
            }
            if (filter != FILTER_LOCAL) {
                for (Track t : online) {
                    if (t.searchable().contains(q)) filtered.add(t);
                }
            }
        }
        adapter.notifyDataSetChanged();

        // Пустой запрос: вместо списка показываем историю и жанры.
        overview.setVisibility(idle ? View.VISIBLE : View.GONE);
        sectionTitle.setVisibility(View.GONE);

        boolean isEmpty = !idle && filtered.isEmpty();
        empty.setVisibility(isEmpty ? View.VISIBLE : View.GONE);
        emptyText.setText("Ничего не найдено");
    }
}
