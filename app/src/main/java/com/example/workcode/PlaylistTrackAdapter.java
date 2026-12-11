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

/** Треки внутри плейлиста: обложка, тексты, длительность и «три точки». */
final class PlaylistTrackAdapter
        extends RecyclerView.Adapter<PlaylistTrackAdapter.Holder> {

    private final List<Track> tracks = new ArrayList<>();
    private final TrackClick onPlay;
    private final TrackClick onMore;

    PlaylistTrackAdapter(TrackClick onPlay, TrackClick onMore) {
        this.onPlay = onPlay;
        this.onMore = onMore;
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
                .inflate(R.layout.item_playlist_track, parent, false);
        return new Holder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, int position) {
        Track track = tracks.get(position);
        holder.title.setText(track.title);
        holder.subtitle.setText(track.artist);
        holder.duration.setText(track.durationText());

        holder.art.setImageDrawable(null);
        holder.art.setTag(track.id);
        AlbumArt.loadAsync(holder.itemView.getContext(), track, bitmap -> {
            if (holder.art.getTag() instanceof Long && (Long) holder.art.getTag() == track.id) {
                holder.art.setImageBitmap(bitmap);
            }
        });

        holder.itemView.setOnClickListener(v -> {
            int pos = holder.getAdapterPosition();
            if (pos != RecyclerView.NO_POSITION) onPlay.onClick(pos);
        });
        holder.more.setOnClickListener(v -> {
            int pos = holder.getAdapterPosition();
            if (pos != RecyclerView.NO_POSITION) onMore.onClick(pos);
        });
    }

    @Override
    public int getItemCount() {
        return tracks.size();
    }

    static final class Holder extends RecyclerView.ViewHolder {
        final TextView title;
        final TextView subtitle;
        final TextView duration;
        final ImageView art;
        final ImageButton more;

        Holder(View itemView) {
            super(itemView);
            title = itemView.findViewById(R.id.title);
            subtitle = itemView.findViewById(R.id.subtitle);
            duration = itemView.findViewById(R.id.duration);
            art = itemView.findViewById(R.id.art);
            more = itemView.findViewById(R.id.trackMore);
        }
    }
}
