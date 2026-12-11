package com.example.workcode;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

/** Горизонтальные полки главного экрана: миксы и недавние. */
final class ShelfAdapter extends RecyclerView.Adapter<ShelfHolder> {

    private final List<HomeShelf> items = new ArrayList<>();
    private final TrackClick onClick;
    private final int cardSizePx;
    private final int cornerPx;
    /** Полки «Недавние»: чистая обложка без плашки с названием поверх. */
    private final boolean cleanCover;

    ShelfAdapter(int cardSizePx, int cornerPx, TrackClick onClick) {
        this(cardSizePx, cornerPx, onClick, false);
    }

    ShelfAdapter(int cardSizePx, int cornerPx, TrackClick onClick, boolean cleanCover) {
        this.cardSizePx = cardSizePx;
        this.cornerPx = cornerPx;
        this.onClick = onClick;
        this.cleanCover = cleanCover;
    }

    void setItems(List<HomeShelf> newItems) {
        items.clear();
        if (newItems != null) items.addAll(newItems);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ShelfHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_shelf_card, parent, false);
        return new ShelfHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ShelfHolder holder, int position) {
        HomeShelf shelf = items.get(position);
        holder.title.setText(shelf.title);
        holder.subtitle.setText(shelf.subtitle);
        holder.overlay.setText(shelf.overlay);
        // В «Недавних» обложка чистая: название и тип только под карточкой.
        int overlayVisibility = cleanCover ? View.GONE : View.VISIBLE;
        holder.overlay.setVisibility(shelf.overlay.isEmpty() ? View.GONE : overlayVisibility);
        holder.overlayBar.setVisibility(shelf.overlay.isEmpty()
                ? View.GONE : overlayVisibility);
        holder.scrim.setVisibility(cleanCover || shelf.overlay.isEmpty()
                ? View.GONE : View.VISIBLE);

        ViewGroup.LayoutParams lp = holder.card.getLayoutParams();
        lp.width = cardSizePx;
        lp.height = cardSizePx;
        holder.card.setLayoutParams(lp);
        holder.card.setRadius(cornerPx);

        holder.art.setVisibility(View.GONE);
        holder.placeholder.setVisibility(View.VISIBLE);
        if (shelf.art != null) {
            final long tag = shelf.art.id;
            holder.art.setTag(tag);
            AlbumArt.loadAsync(holder.itemView.getContext(), shelf.art, bitmap -> {
                if (bitmap == null) return;
                if (holder.art.getTag() instanceof Long && (Long) holder.art.getTag() == tag) {
                    holder.art.setImageBitmap(bitmap);
                    holder.art.setVisibility(View.VISIBLE);
                    holder.placeholder.setVisibility(View.GONE);
                }
            });
        }

        holder.itemView.setOnClickListener(v -> {
            int pos = holder.getAdapterPosition();
            if (pos != RecyclerView.NO_POSITION) onClick.onClick(pos);
        });
    }

    @Override
    public int getItemCount() {
        return items.size();
    }
}
