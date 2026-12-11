package com.example.workcode;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

/** Горизонтальные колонки «Слушать музыку»: по три трека в каждой. */
final class StationAdapter extends RecyclerView.Adapter<StationHolder> {

    private final List<HomeStation> items = new ArrayList<>();
    private final TrackClick onPlay;
    private final StationTrackMore onMore;
    private final int columnWidthPx;

    StationAdapter(int columnWidthPx, TrackClick onPlay, StationTrackMore onMore) {
        this.columnWidthPx = columnWidthPx;
        this.onPlay = onPlay;
        this.onMore = onMore;
    }

    void setItems(List<HomeStation> newItems) {
        items.clear();
        if (newItems != null) items.addAll(newItems);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public StationHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_station, parent, false);
        ViewGroup.LayoutParams lp = view.getLayoutParams();
        lp.width = columnWidthPx;
        view.setLayoutParams(lp);
        return new StationHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull StationHolder holder, int position) {
        HomeStation station = items.get(position);
        holder.rows.removeAllViews();
        LayoutInflater inflater = LayoutInflater.from(holder.itemView.getContext());
        for (Track track : station.tracks) {
            View row = inflater.inflate(R.layout.item_station_row, holder.rows, false);
            ((TextView) row.findViewById(R.id.stationTitle)).setText(track.title);
            ((TextView) row.findViewById(R.id.stationArtist)).setText(track.artist);

            ImageView art = row.findViewById(R.id.stationArt);
            art.setVisibility(View.GONE);
            art.setTag(track.id);
            AlbumArt.loadAsync(row.getContext(), track, bitmap -> {
                if (bitmap == null) return;
                if (art.getTag() instanceof Long && (Long) art.getTag() == track.id) {
                    art.setImageBitmap(bitmap);
                    art.setVisibility(View.VISIBLE);
                }
            });

            row.setOnClickListener(v -> onPlay.onClick(trackIndexOf(track)));
            ImageButton more = row.findViewById(R.id.stationMore);
            more.setOnClickListener(v -> onMore.onMore(track));
            holder.rows.addView(row);
        }
    }

    /** Индекс трека в общей очереди станций (порядок колонок и строк). */
    private int trackIndexOf(Track track) {
        int index = 0;
        for (HomeStation station : items) {
            for (Track t : station.tracks) {
                if (t == track) return index;
                index++;
            }
        }
        return 0;
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    /** Станция по индексу (для общей очереди воспроизведения). */
    HomeStation stationAt(int index) {
        if (index < 0 || index >= items.size()) return null;
        return items.get(index);
    }
}
