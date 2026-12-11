package com.example.workcode;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

/** Список треков: название, исполнитель, длительность и меню действий. */
final class TrackAdapter extends RecyclerView.Adapter<TrackAdapter.Holder> {

    private final List<Track> tracks;
    private final TrackClick onClick;
    private final Fragment fragment;

    TrackAdapter(List<Track> tracks, TrackClick onClick) {
        this(tracks, onClick, null);
    }

    /** С фрагментом строки получают меню «три точки» и долгое нажатие. */
    TrackAdapter(List<Track> tracks, TrackClick onClick, Fragment fragment) {
        this.tracks = tracks;
        this.onClick = onClick;
        this.fragment = fragment;
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_track, parent, false);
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
            // Строка могла быть переиспользована под другой трек.
            if (holder.art.getTag() instanceof Long && (Long) holder.art.getTag() == track.id) {
                holder.art.setImageBitmap(bitmap);
            }
        });

        holder.itemView.setOnClickListener(v -> {
            int pos = holder.getAdapterPosition();
            if (pos != RecyclerView.NO_POSITION) onClick.onClick(pos);
        });

        // «Три точки» и долгое нажатие открывают меню, не запуская воспроизведение.
        boolean enabled = fragment != null;
        holder.more.setVisibility(enabled ? View.VISIBLE : View.GONE);
        holder.more.setOnClickListener(v -> {
            int pos = holder.getAdapterPosition();
            if (pos != RecyclerView.NO_POSITION) openMenu(tracks.get(pos));
        });
        holder.itemView.setOnLongClickListener(enabled ? v -> {
            int pos = holder.getAdapterPosition();
            if (pos != RecyclerView.NO_POSITION) openMenu(tracks.get(pos));
            return true;
        } : null);
    }

    private void openMenu(Track track) {
        if (fragment == null) return;
        new TrackMenuSheet(fragment, track, track.title, track.artist, null).show();
    }

    @Override
    public int getItemCount() {
        return tracks.size();
    }

    static final class Holder extends RecyclerView.ViewHolder {
        final TextView title;
        final TextView subtitle;
        final TextView duration;
        final android.widget.ImageView art;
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
