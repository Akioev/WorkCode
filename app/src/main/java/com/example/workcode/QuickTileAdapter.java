package com.example.workcode;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

/** Сетка быстрого доступа на «Главной»: «Избранное», «Моя волна» и плейлисты. */
final class QuickTileAdapter extends RecyclerView.Adapter<QuickTileHolder> {

    private final List<HomeTile> items = new ArrayList<>();
    private final TrackClick onTile;

    QuickTileAdapter(TrackClick onTile) {
        this.onTile = onTile;
    }

    void setItems(List<HomeTile> newItems) {
        items.clear();
        if (newItems != null) items.addAll(newItems);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public QuickTileHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_quick_tile, parent, false);
        return new QuickTileHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull QuickTileHolder holder, int position) {
        HomeTile tile = items.get(position);
        holder.title.setText(tile.title);
        holder.icon.setImageResource(tile.iconRes);
        holder.icon.setColorFilter(tile.iconTint);

        // Плейлист с обложкой: показываем мини-обложку вместо иконки.
        boolean hasArt = tile.art != null;
        holder.artCard.setVisibility(hasArt ? View.VISIBLE : View.GONE);
        holder.icon.setVisibility(hasArt ? View.GONE : View.VISIBLE);
        if (hasArt) {
            final long tag = tile.art.id;
            holder.art.setTag(tag);
            AlbumArt.loadAsync(holder.itemView.getContext(), tile.art, bitmap -> {
                if (bitmap == null) return;
                if (holder.art.getTag() instanceof Long && (Long) holder.art.getTag() == tag) {
                    holder.art.setImageBitmap(bitmap);
                }
            });
        }

        holder.itemView.setOnClickListener(v -> {
            int pos = holder.getAdapterPosition();
            if (pos != RecyclerView.NO_POSITION) onTile.onClick(pos);
        });
    }

    @Override
    public int getItemCount() {
        return items.size();
    }
}
