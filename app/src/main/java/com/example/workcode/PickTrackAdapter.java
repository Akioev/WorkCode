package com.example.workcode;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

/** Список треков библиотеки в шторке «Добавить треки» с чекбоксом выбора. */
final class PickTrackAdapter extends RecyclerView.Adapter<PickTrackAdapter.Holder> {

    private final List<Track> tracks = new ArrayList<>();
    private final java.util.Set<Long> selected;
    private final TrackClick onToggle;

    PickTrackAdapter(java.util.Set<Long> selected, TrackClick onToggle) {
        this.selected = selected;
        this.onToggle = onToggle;
    }

    void setTracks(List<Track> newTracks) {
        tracks.clear();
        if (newTracks != null) tracks.addAll(newTracks);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_pick_track, parent, false);
        return new Holder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, int position) {
        Track track = tracks.get(position);
        holder.title.setText(track.title);
        holder.subtitle.setText(track.artist);
        holder.check.setImageResource(selected.contains(track.id)
                ? R.drawable.ic_check_circle
                : R.drawable.ic_check_circle_off);

        holder.art.setImageDrawable(null);
        holder.art.setTag(track.id);
        AlbumArt.loadAsync(holder.itemView.getContext(), track, bitmap -> {
            if (holder.art.getTag() instanceof Long && (Long) holder.art.getTag() == track.id) {
                holder.art.setImageBitmap(bitmap);
            }
        });

        holder.itemView.setOnClickListener(v -> {
            int pos = holder.getAdapterPosition();
            if (pos == RecyclerView.NO_POSITION) return;
            Track t = tracks.get(pos);
            if (!selected.remove(t.id)) selected.add(t.id);
            notifyItemChanged(pos);
            onToggle.onClick(pos);
        });
    }

    @Override
    public int getItemCount() {
        return tracks.size();
    }

    static final class Holder extends RecyclerView.ViewHolder {
        final TextView title;
        final TextView subtitle;
        final ImageView art;
        final ImageView check;

        Holder(View itemView) {
            super(itemView);
            title = itemView.findViewById(R.id.title);
            subtitle = itemView.findViewById(R.id.subtitle);
            art = itemView.findViewById(R.id.art);
            check = itemView.findViewById(R.id.check);
        }
    }
}
