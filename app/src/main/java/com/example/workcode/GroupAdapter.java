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

/** Группы «Моей волны»: альбомы карточками и исполнители строками. */
final class GroupAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {

    private static final int TYPE_ALBUM = 0;
    private static final int TYPE_ARTIST = 1;

    private final List<GroupItem> items = new ArrayList<>();
    private final GroupClick onClick;
    private boolean albumsMode = true;

    GroupAdapter(GroupClick onClick) {
        this.onClick = onClick;
    }

    void setItems(List<GroupItem> newItems, boolean albums) {
        this.albumsMode = albums;
        items.clear();
        items.addAll(newItems);
        notifyDataSetChanged();
    }

    @Override
    public int getItemViewType(int position) {
        return albumsMode ? TYPE_ALBUM : TYPE_ARTIST;
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        LayoutInflater inflater = LayoutInflater.from(parent.getContext());
        if (viewType == TYPE_ALBUM) {
            return new AlbumHolder(inflater.inflate(R.layout.item_album_card, parent, false));
        }
        return new ArtistHolder(inflater.inflate(R.layout.item_artist, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
        GroupItem item = items.get(position);
        ImageView art = holder.itemView.findViewById(R.id.art);
        ((TextView) holder.itemView.findViewById(R.id.title)).setText(item.title);
        ((TextView) holder.itemView.findViewById(R.id.subtitle)).setText(item.subtitle);

        // Обложка первого трека, если есть; иначе остаётся нота/микрофон-заглушка.
        if (art != null) {
            art.setImageDrawable(null);
            art.setVisibility(View.GONE);
            if (!item.tracks.isEmpty()) {
                final Track first = item.tracks.get(0);
                art.setTag(first.id);
                AlbumArt.loadAsync(holder.itemView.getContext(), first, bitmap -> {
                    if (bitmap == null) return;
                    if (art.getTag() instanceof Long && (Long) art.getTag() == first.id) {
                        art.setImageBitmap(bitmap);
                        art.setVisibility(View.VISIBLE);
                    }
                });
            }
        }

        holder.itemView.setOnClickListener(v -> {
            int pos = holder.getAdapterPosition();
            if (pos != RecyclerView.NO_POSITION) onClick.onGroup(items.get(pos));
        });
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static final class AlbumHolder extends RecyclerView.ViewHolder {
        AlbumHolder(View itemView) {
            super(itemView);
        }
    }

    static final class ArtistHolder extends RecyclerView.ViewHolder {
        ArtistHolder(View itemView) {
            super(itemView);
        }
    }
}
