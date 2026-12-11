package com.example.workcode;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.PagerSnapHelper;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** «Главная»: быстрый доступ, станции, миксы и недавнее. */
public class LibraryFragment extends Fragment implements ServicesListener {

    private static final int FILTER_ALL = 0;
    private static final int FILTER_LIBRARY = 1;
    private static final int FILTER_ONLINE = 2;

    private final List<Track> tracks = new ArrayList<>();
    private final List<HomeTile> tiles = new ArrayList<>();
    private final List<HomeShelf> mixes = new ArrayList<>();
    private final List<HomeShelf> recents = new ArrayList<>();

    private QuickTileAdapter tileAdapter;
    private StationAdapter stationAdapter;
    private ShelfAdapter mixAdapter;
    private ShelfAdapter recentAdapter;
    private RecyclerView quickGrid;
    private RecyclerView stationList;
    private View stationHeader;
    private RecyclerView mixList;
    private RecyclerView recentList;
    private TextView filterAll;
    private TextView filterLibrary;
    private TextView filterOnline;
    private int filter = FILTER_ALL;

    /** Онлайн-подборка станций уже запрошена: повторно не дёргаем сеть. */
    private boolean onlineStationsRequested;

    /** Загруженная онлайн-подборка: идёт и в станции, и в карточку «Топ дня». */
    private final List<Track> topOnline = new ArrayList<>();

    private WaveEngine engine;

    /** Жёлтая точка на кнопке «Сервисы»: аккаунт VK подключён. */
    private View servicesDot;

    private final WaveListener waveListener = this::onWaveStateChanged;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View root = inflater.inflate(R.layout.fragment_library, container, false);

        filterAll = root.findViewById(R.id.filterAll);
        filterLibrary = root.findViewById(R.id.filterLibrary);
        filterOnline = root.findViewById(R.id.filterOnline);

        quickGrid = root.findViewById(R.id.quickGrid);
        stationList = root.findViewById(R.id.stationList);
        stationHeader = root.findViewById(R.id.stationHeader);
        mixList = root.findViewById(R.id.mixList);
        recentList = root.findViewById(R.id.recentList);

        // Сетка быстрого доступа: 2 колонки с зазором 8dp.
        tileAdapter = new QuickTileAdapter(this::onTileClick);
        quickGrid.setLayoutManager(new GridLayoutManager(getContext(), 2));
        // Отступы заданы margin карточки (6dp) и padding списка (10dp): 16dp по краям, 12dp между.
        quickGrid.setAdapter(tileAdapter);

        // Колонки станций: ~86% ширины экрана, по 3 трека.
        int width = (int) (getResources().getDisplayMetrics().widthPixels * 0.86f) - dp(16);
        stationAdapter = new StationAdapter(width,
                position -> playQueue(stationQueue(), position),
                this::openTrackMenu);
        stationList.setLayoutManager(new LinearLayoutManager(getContext(),
                LinearLayoutManager.HORIZONTAL, false));
        stationList.setAdapter(stationAdapter);
        new PagerSnapHelper().attachToRecyclerView(stationList);
        stationList.addItemDecoration(new ShelfSpacing(dp(12)));

        mixAdapter = new ShelfAdapter(dp(152), dp(12), this::onMixClick);
        mixList.setLayoutManager(new LinearLayoutManager(getContext(),
                LinearLayoutManager.HORIZONTAL, false));
        mixList.setAdapter(mixAdapter);
        mixList.addItemDecoration(new ShelfSpacing(dp(12)));

        // «Недавние»: чистая обложка без плашки поверх.
        recentAdapter = new ShelfAdapter(dp(124), dp(10), this::onRecentClick, true);
        recentList.setLayoutManager(new LinearLayoutManager(getContext(),
                LinearLayoutManager.HORIZONTAL, false));
        recentList.setAdapter(recentAdapter);
        recentList.addItemDecoration(new ShelfSpacing(dp(12)));

        filterAll.setOnClickListener(v -> setFilter(FILTER_ALL));
        filterLibrary.setOnClickListener(v -> setFilter(FILTER_LIBRARY));
        filterOnline.setOnClickListener(v -> setFilter(FILTER_ONLINE));

        // Обновление локальной медиатеки.
        root.findViewById(R.id.refreshLibrary).setOnClickListener(v -> refreshLibrary());

        // Сервисы: подключение VK и точка-индикатор аккаунта.
        servicesDot = root.findViewById(R.id.servicesDot);
        root.findViewById(R.id.servicesButton).setOnClickListener(v -> openServices());
        updateServicesDot();

        rebuild();
        return root;
    }

    private int dp(int value) {
        return Math.round(getResources().getDisplayMetrics().density * value);
    }

    @Override
    public void onResume() {
        super.onResume();
        // Только что прослушанный плейлист сразу поднимается на 3-ю позицию плиток.
        rebuild();
        updateServicesDot();
    }

    /** Открывает шторку подключения сервисов. */
    private void openServices() {
        if (getActivity() == null) return;
        ServicesSheet sheet = new ServicesSheet();
        sheet.show(getParentFragmentManager(), "services");
    }

    private void updateServicesDot() {
        if (servicesDot == null || getContext() == null) return;
        // Точка горит, если активен YouTube Music или подключена VK Музыка.
        boolean active = new YtAuthStore(requireContext()).isEnabled()
                || new VkAuthStore(requireContext()).isConnected();
        servicesDot.setVisibility(active ? View.VISIBLE : View.GONE);
    }

    /** Аккаунт подключён или отключён: обновляем индикатор и онлайн-подборку. */
    @Override
    public void onVkSessionChanged() {
        updateServicesDot();
        onlineStationsRequested = false;
        rebuild();
    }

    @Override
    public void onStart() {
        super.onStart();
        if (!(getActivity() instanceof MainActivity)) return;
        // Движок живёт в Activity: поток продолжается при переключении вкладок.
        engine = ((MainActivity) getActivity()).waveEngine();
        engine.setListener(waveListener);
    }

    @Override
    public void onStop() {
        super.onStop();
        if (engine != null) engine.setListener(null);
    }

    void onMediaItemTransition() {
        if (engine == null || !(getActivity() instanceof MainActivity)) return;
        engine.onMediaItemTransition(((MainActivity) getActivity()).player());
    }

    /** Состояние потока: на «Главной» поток представлен плиткой, отдельной кнопки нет. */
    private void onWaveStateChanged(boolean active) {
    }

    void setTracks(List<Track> newTracks) {
        tracks.clear();
        if (newTracks != null) tracks.addAll(newTracks);
        rebuild();
    }

    // --- фильтры ---

    private void setFilter(int newFilter) {
        filter = newFilter;
        rebuild();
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

    // --- построение экрана ---

    private void rebuild() {
        if (quickGrid == null || !(getActivity() instanceof MainActivity)) return;
        MainActivity activity = (MainActivity) getActivity();
        LibraryStore store = activity.store();

        styleChip(filterAll, filter == FILTER_ALL);
        styleChip(filterLibrary, filter == FILTER_LIBRARY);
        styleChip(filterOnline, filter == FILTER_ONLINE);

        boolean showLocal = filter != FILTER_ONLINE;
        boolean showOnline = filter != FILTER_LIBRARY;

        // Быстрый доступ: «Избранное», «Моя волна», затем только недавно прослушанные
        // плейлисты (до 4). Просто созданные плейлисты сюда не попадают.
        tiles.clear();
        if (showLocal) {
            tiles.add(new HomeTile(HomeTile.ACTION_FAVORITES, "Избранное",
                    R.drawable.ic_heart_big, 0xFFFFD54F, 0xFF282828, null, null));
            tiles.add(new HomeTile(HomeTile.ACTION_WAVE, "Моя волна",
                    R.drawable.ic_wave_small, 0xFFFFD54F, 0xFF282828, null, null));
            if (store != null) {
                int added = 0;
                for (String name : store.getRecentPlaylistIds()) {
                    if (added >= 4) break;
                    List<Long> ids = store.playlistTracks(name);
                    Track art = ids.isEmpty() ? null : activity.trackById(ids.get(0));
                    tiles.add(new HomeTile(HomeTile.ACTION_PLAYLIST, name,
                            R.drawable.ic_wave_small, 0xFFFFD54F, 0xFF282828, art, name));
                    added++;
                }
            }
        }
        tileAdapter.setItems(tiles);
        quickGrid.setVisibility(tiles.isEmpty() ? View.GONE : View.VISIBLE);

        // Станции: по 3 трека (последняя колонка может быть короче).
        List<Track> pool = stationPool(activity, store);
        List<HomeStation> stations = new ArrayList<>();
        for (int i = 0; i < pool.size() && stations.size() < 8; i += 3) {
            stations.add(new HomeStation(
                    new ArrayList<>(pool.subList(i, Math.min(pool.size(), i + 3)))));
        }
        stationAdapter.setItems(stations);
        // Заголовок прячем только пока нет ни одного трека.
        int stationVisibility = stations.isEmpty() ? View.GONE : View.VISIBLE;
        stationHeader.setVisibility(stationVisibility);
        stationList.setVisibility(stationVisibility);

        // Параллельно догружаем онлайн-подборку, чтобы колонок было больше.
        if (showOnline) loadOnlineStations();

        // Миксы по исполнителям из медиатеки.
        mixes.clear();
        if (showLocal) {
            for (Map.Entry<String, List<Track>> entry : byArtist().entrySet()) {
                if (mixes.size() >= 8) break;
                List<Track> list = entry.getValue();
                mixes.add(new HomeShelf("Микс: " + entry.getKey(),
                        artistNames(list), "Микс", list, list.get(0)));
            }
        }
        if (showOnline) {
            mixes.add(new HomeShelf("Топ дня", "Онлайн-подборка", "Топ дня",
                    new ArrayList<>(topOnline), topOnline.isEmpty() ? null : topOnline.get(0)));
        }
        mixAdapter.setItems(mixes);
        mixList.setVisibility(mixes.isEmpty() ? View.GONE : View.VISIBLE);

        // Недавние: локальные альбомы и плейлисты.
        recents.clear();
        if (showLocal) {
            for (TrackGroups.Album album : TrackGroups.albums(tracks)) {
                if (recents.size() >= 8) break;
                recents.add(new HomeShelf(album.name, album.artist, "Альбом",
                        album.tracks, album.tracks.get(0)));
            }
            if (store != null) {
                for (Map.Entry<String, List<Long>> entry : store.allPlaylists().entrySet()) {
                    if (recents.size() >= 12) break;
                    List<Track> list = new ArrayList<>();
                    for (Long id : entry.getValue()) {
                        Track t = activity.trackById(id);
                        if (t != null) list.add(t);
                    }
                    recents.add(new HomeShelf(entry.getKey(), "Плейлист", "Плейлист",
                            list, list.isEmpty() ? null : list.get(0)));
                }
            }
        }
        recentAdapter.setItems(recents);
        recentList.setVisibility(recents.isEmpty() ? View.GONE : View.VISIBLE);
    }

    /** Пул треков для станций: локальные, избранное и закэшированные онлайн-треки. */
    private List<Track> stationPool(MainActivity activity, LibraryStore store) {
        LinkedHashMap<String, Track> pool = new LinkedHashMap<>();
        if (filter != FILTER_ONLINE) {
            for (Track t : tracks) pool.put(t.data, t);
            if (store != null) {
                for (Long id : store.favorites()) {
                    Track t = activity.trackById(id);
                    if (t != null) pool.put(t.data, t);
                }
            }
        }
        if (filter != FILTER_LIBRARY && store != null) {
            for (Long id : store.cachedIds()) {
                Track t = store.cachedTrack(id);
                if (t != null && !pool.containsKey(t.data)) pool.put(t.data, t);
            }
        }
        List<Track> list = new ArrayList<>(pool.values());
        java.util.Collections.shuffle(list);
        return list;
    }

    /** Параллельно подгружает онлайн-подборку для станций и обновляет колонки. */
    private void loadOnlineStations() {
        if (onlineStationsRequested || filter == FILTER_LIBRARY) return;
        onlineStationsRequested = true;
        if (getContext() != null) {
            int source = OnlineSources.current(requireContext());
            // При активном YouTube Music подборку дают его чарты.
            if (source == OnlineSources.YOUTUBE) {
                new YtMusicProvider(new YtAuthStore(requireContext()))
                        .getPopularTracks(new HomeStationsYtResult(this));
                return;
            }
            // С подключённым VK подборку дают рекомендации VK Музыки.
            VkAuthStore vk = new VkAuthStore(requireContext());
            if (source == OnlineSources.VK) {
                new VkMusicProvider(vk).getRecommendations(30, new HomeStationsVkResult(this));
                return;
            }
        }
        // Запрос по исполнителю из медиатеки, иначе общая подборка.
        String query = "";
        if (!tracks.isEmpty()) {
            query = tracks.get((int) (Math.random() * tracks.size())).artist;
        }
        new OnlineProvider().fetchPage(query, 1, new java.util.HashSet<>(),
                new HomeStationsResult(this));
    }

    /** VK не ответил: возвращаемся к обычной онлайн-подборке. */
    void fallbackOnlineStations() {
        if (!isAdded() || getActivity() == null) return;
        onlineStationsRequested = false;
        String query = "";
        if (!tracks.isEmpty()) {
            query = tracks.get((int) (Math.random() * tracks.size())).artist;
        }
        new OnlineProvider().fetchPage(query, 1, new java.util.HashSet<>(),
                new HomeStationsResult(this));
    }

    /** Онлайн-треки для станций: кэшируются и добавляются в колонки без мерцания. */
    void onOnlineStations(List<Track> online) {
        if (!isAdded() || online == null || online.isEmpty()) return;
        if (!(getActivity() instanceof MainActivity)) return;
        LibraryStore store = ((MainActivity) getActivity()).store();
        for (Track t : online) store.cacheTrack(t);

        // Подборка для «Топ дня»: обложка первого трека с картинкой.
        topOnline.clear();
        topOnline.addAll(online);

        // Объединяем без дубликатов: сначала уже показанные, затем новые онлайн-треки.
        java.util.LinkedHashMap<String, Track> merged = new java.util.LinkedHashMap<>();
        for (int i = 0; i < stationAdapter.getItemCount(); i++) {
            HomeStation station = stationAdapter.stationAt(i);
            if (station == null) continue;
            for (Track t : station.tracks) merged.put(t.data, t);
        }
        for (Track t : online) merged.put(t.data, t);

        List<Track> pool = new ArrayList<>(merged.values());
        List<HomeStation> stations = new ArrayList<>();
        for (int i = 0; i < pool.size() && stations.size() < 8; i += 3) {
            stations.add(new HomeStation(
                    new ArrayList<>(pool.subList(i, Math.min(pool.size(), i + 3)))));
        }
        stationAdapter.setItems(stations);
        int visibility = stations.isEmpty() ? View.GONE : View.VISIBLE;
        stationHeader.setVisibility(visibility);
        stationList.setVisibility(visibility);

        // «Топ дня» к этому моменту уже в mixes: перерисовываем полку с обложкой.
        for (int i = 0; i < mixes.size(); i++) {
            if (!"Топ дня".equals(mixes.get(i).overlay)) continue;
            mixes.set(i, new HomeShelf("Топ дня", "Онлайн-подборка", "Топ дня",
                    new ArrayList<>(topOnline), topOnline.get(0)));
            mixAdapter.setItems(mixes);
            break;
        }
    }

    private List<Track> stationQueue() {
        List<Track> queue = new ArrayList<>();
        for (int i = 0; i < stationAdapter.getItemCount(); i++) {
            HomeStation station = stationAdapter.stationAt(i);
            if (station != null) queue.addAll(station.tracks);
        }
        return queue;
    }

    private Map<String, List<Track>> byArtist() {
        Map<String, List<Track>> map = new java.util.TreeMap<>();
        for (Track t : tracks) {
            List<Track> list = map.get(t.artist);
            if (list == null) {
                list = new ArrayList<>();
                map.put(t.artist, list);
            }
            list.add(t);
        }
        return map;
    }

    private static String artistNames(List<Track> list) {
        StringBuilder sb = new StringBuilder();
        for (Track t : list) {
            if (sb.indexOf(t.artist) >= 0) continue;
            if (sb.length() > 0) sb.append(", ");
            sb.append(t.artist);
        }
        return sb.toString();
    }

    // --- действия ---

    private void playQueue(List<Track> queue, int index) {
        if (queue.isEmpty() || !(getActivity() instanceof MainActivity)) return;
        if (engine != null) engine.deactivate();
        ((MainActivity) getActivity()).playTracks(queue, index);
    }

    private void onTileClick(int position) {
        if (position < 0 || position >= tiles.size()) return;
        HomeTile tile = tiles.get(position);
        if (tile.action == HomeTile.ACTION_FAVORITES) {
            open(PlaylistFragment.newFavorites());
        } else if (tile.action == HomeTile.ACTION_WAVE) {
            if (engine != null) engine.start(0);
        } else {
            open(PlaylistFragment.newInstance(tile.playlist));
        }
    }

    private void onMixClick(int position) {
        if (position < 0 || position >= mixes.size()) return;
        HomeShelf shelf = mixes.get(position);
        if (!shelf.tracks.isEmpty()) playQueue(shelf.tracks, 0);
    }

    private void onRecentClick(int position) {
        if (position < 0 || position >= recents.size()) return;
        HomeShelf shelf = recents.get(position);
        if ("Плейлист".equals(shelf.overlay)) {
            open(PlaylistFragment.newInstance(shelf.title));
        } else if (!shelf.tracks.isEmpty()) {
            open(PlaylistFragment.newReadOnly(shelf.title, shelf.tracks));
        }
    }

    private void open(androidx.fragment.app.Fragment fragment) {
        requireActivity().getSupportFragmentManager()
                .beginTransaction()
                .replace(R.id.content, fragment)
                .addToBackStack(null)
                .commit();
    }

    /** Меню трека из станции: та же тёмная шторка, что и на остальных экранах. */
    private void openTrackMenu(Track track) {
        if (track == null) return;
        new TrackMenuSheet(this, track, track.title, track.artist, null).show();
    }

    /** Перечитывает локальные треки и обновляет экран. */
    private void refreshLibrary() {
        if (!(getActivity() instanceof MainActivity)) return;
        MainActivity activity = (MainActivity) getActivity();
        activity.reloadLibrary();
        tracks.clear();
        if (activity.tracks() != null) tracks.addAll(activity.tracks());
        onlineStationsRequested = false;
        rebuild();
        Toast.makeText(getContext(), "Медиатека обновлена", Toast.LENGTH_SHORT).show();
    }
}
