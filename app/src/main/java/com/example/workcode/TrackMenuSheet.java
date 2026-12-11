package com.example.workcode;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.bottomsheet.BottomSheetDialog;

import java.util.List;

/**
 * Единая тёмная шторка действий с треком: избранное и добавление в плейлист.
 * Используется на экране плеера, в «Моей волне» и в «Поиске».
 */
final class TrackMenuSheet {

    private final Fragment fragment;
    private final Track track;
    private final String title;
    private final String artist;
    private final Runnable onFavoriteChanged;

    TrackMenuSheet(Fragment fragment, Track track, String title, String artist,
                   Runnable onFavoriteChanged) {
        this.fragment = fragment;
        this.track = track;
        this.title = title;
        this.artist = artist;
        this.onFavoriteChanged = onFavoriteChanged;
    }

    private LibraryStore store() {
        if (fragment.getActivity() instanceof MainActivity) {
            return ((MainActivity) fragment.getActivity()).store();
        }
        return null;
    }

    void show() {
        LibraryStore store = store();
        if (store == null) return;
        Context context = fragment.requireContext();
        BottomSheetDialog dialog = new BottomSheetDialog(context);
        View content = LayoutInflater.from(context)
                .inflate(R.layout.sheet_track_menu, null);
        dialog.setContentView(content);

        ((TextView) content.findViewById(R.id.menuTitle)).setText(title);
        ((TextView) content.findViewById(R.id.menuArtist)).setText(artist);

        // Мини-обложка: нота остаётся, если картинки нет.
        ImageView art = content.findViewById(R.id.menuArt);
        art.setVisibility(View.GONE);
        if (track != null) {
            if (track.cover.startsWith("http")) {
                // Онлайн-обложка грузится по URL поверх ноты-заглушки.
                AlbumArt.loadUrlAsync(track.cover, bitmap -> {
                    if (bitmap == null) return;
                    art.setImageBitmap(bitmap);
                    art.setVisibility(View.VISIBLE);
                });
            } else {
                AlbumArt.loadAsync(context, track, bitmap -> {
                    if (bitmap == null) return;
                    art.setImageBitmap(bitmap);
                    art.setVisibility(View.VISIBLE);
                });
            }
        }

        // Иконка и текст пункта избранного зависят от текущего состояния.
        boolean favorite = track != null && store.isFavorite(track.id);
        ImageView heart = content.findViewById(R.id.menuFavoriteIcon);
        TextView favoriteText = content.findViewById(R.id.menuFavoriteText);
        heart.setImageResource(favorite ? R.drawable.ic_heart_filled : R.drawable.ic_heart);
        heart.setColorFilter(context.getColor(
                favorite ? R.color.accent : R.color.text_inactive));
        favoriteText.setText(favorite ? "Убрать из избранного" : "Добавить в избранное");

        content.findViewById(R.id.menuFavorite).setOnClickListener(v -> {
            if (track != null) {
                // Метаданные сохраняем, чтобы онлайн-трек не потерялся в «Коллекции».
                store.cacheTrack(track);
                store.toggleFavorite(track.id);
                if (onFavoriteChanged != null) onFavoriteChanged.run();
            }
            dialog.dismiss();
        });
        content.findViewById(R.id.menuAddToPlaylist).setOnClickListener(v -> {
            dialog.dismiss();
            showPlaylistPicker();
        });
        dialog.show();
    }

    /** Выбор плейлиста (или создание нового) для трека. */
    private void showPlaylistPicker() {
        LibraryStore store = store();
        if (store == null) return;
        Context context = fragment.requireContext();
        BottomSheetDialog dialog = new BottomSheetDialog(context);
        View content = LayoutInflater.from(context)
                .inflate(R.layout.sheet_choose_playlist, null);
        dialog.setContentView(content);

        RecyclerView list = content.findViewById(R.id.chooseList);
        list.setLayoutManager(new LinearLayoutManager(context));
        List<String> names = store.playlistNames();
        list.setAdapter(new SimpleTextAdapter(names, position -> {
            String name = names.get(position);
            if (track != null) {
                store.cacheTrack(track);
                store.addToPlaylist(name, track.id);
                Toast.makeText(context, "Добавлено в «" + name + "»",
                        Toast.LENGTH_SHORT).show();
            }
            dialog.dismiss();
        }));

        content.findViewById(R.id.chooseNew).setOnClickListener(v -> {
            dialog.dismiss();
            new NewPlaylistSheet(context, name -> {
                store.createPlaylist(name);
                if (track != null) {
                    store.cacheTrack(track);
                    store.addToPlaylist(name.trim(), track.id);
                }
                Toast.makeText(context, "Добавлено в «" + name.trim() + "»",
                        Toast.LENGTH_SHORT).show();
            }).show();
        });
        dialog.show();
    }
}
