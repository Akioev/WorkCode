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

/** «Коллекция»: заголовки на всю ширину и карточки в режиме сетки или списка. */
final class CollectionAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {

    private final List<CollectionItem> items = new ArrayList<>();
    private final TrackClick onOpen;
    private final TrackClick onMenu;
    private final TrackClick onFavorites;
    private boolean listMode;

    CollectionAdapter(TrackClick onOpen, TrackClick onMenu, TrackClick onFavorites) {
        this.onOpen = onOpen;
        this.onMenu = onMenu;
        this.onFavorites = onFavorites;
    }

    void setItems(List<CollectionItem> newItems, boolean listMode) {
        this.listMode = listMode;
        items.clear();
        items.addAll(newItems);
        notifyDataSetChanged();
    }

    boolean isFullWidth(int position) {
        if (position < 0 || position >= items.size()) return true;
        return items.get(position).type == CollectionItem.TYPE_HEADER || listMode;
    }

    int spanIndex(int position) {
        if (position <= 0 || position >= items.size()) return 0;
        int index = 0;
        for (int i = position - 1; i >= 0; i--) {
            if (items.get(i).type == CollectionItem.TYPE_HEADER) {
                index = 0;
                break;
            }
            index = (index + 1) % 2;
        }
        return index;
    }

    @Override
    public int getItemViewType(int position) {
        return items.get(position).type;
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        LayoutInflater inflater = LayoutInflater.from(parent.getContext());
        if (viewType == CollectionItem.TYPE_HEADER) {
            TextView tv = new TextView(parent.getContext());
            tv.setLayoutParams(new ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            tv.setTextColor(parent.getContext().getColor(R.color.accent));
            tv.setTextSize(12f);
            tv.setPadding(6, 12, 6, 6);
            return new HeaderHolder(tv);
        }
        if (viewType == CollectionItem.TYPE_FAVORITES) {
            return new FavoritesHolder(inflater.inflate(R.layout.item_favorites_card, parent, false));
        }
        if (listMode) {
            return new RowHolder(inflater.inflate(R.layout.item_collection_row, parent, false));
        }
        return new CardHolder(inflater.inflate(R.layout.item_playlist_card, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
        CollectionItem item = items.get(position);
        int pos = holder.getAdapterPosition();
        if (holder instanceof HeaderHolder) {
            ((HeaderHolder) holder).text.setText(item.title);
            return;
        }
        if (holder instanceof FavoritesHolder) {
            FavoritesHolder favorites = (FavoritesHolder) holder;
            favorites.count.setText(item.count + " " + PlaylistFragment.countWord(item.count));
            favorites.itemView.setOnClickListener(v -> {
                if (pos != RecyclerView.NO_POSITION) onFavorites.onClick(pos);
            });
            return;
        }
        if (holder instanceof RowHolder) {
            RowHolder row = (RowHolder) holder;
            row.title.setText(item.title);
            row.subtitle.setText(item.subtitle);
            bindArt(row.art, row.placeholder, item.art);
            row.itemView.setOnClickListener(v -> {
                if (pos != RecyclerView.NO_POSITION) onOpen.onClick(pos);
            });
            row.itemView.setOnLongClickListener(v -> {
                if (pos != RecyclerView.NO_POSITION && item.kind == CollectionItem.KIND_PLAYLIST) {
                    onMenu.onClick(pos);
                }
                return true;
            });
            return;
        }
        CardHolder card = (CardHolder) holder;
        card.name.setText(item.title);
        card.count.setText(item.count + " " + PlaylistFragment.countWord(item.count));
        bindArt(card.cover, card.placeholder, item.art);
        card.itemView.setOnClickListener(v -> {
            if (pos != RecyclerView.NO_POSITION) onOpen.onClick(pos);
        });
        card.more.setVisibility(item.kind == CollectionItem.KIND_PLAYLIST
                ? View.VISIBLE : View.GONE);
        card.more.setOnClickListener(v -> {
            if (pos != RecyclerView.NO_POSITION) onMenu.onClick(pos);
        });
        card.itemView.setOnLongClickListener(v -> {
            if (pos != RecyclerView.NO_POSITION && item.kind == CollectionItem.KIND_PLAYLIST) {
                onMenu.onClick(pos);
            }
            return true;
        });
    }

    /** Обложка первого трека поверх заглушки; без картинки остаётся вектор. */
    private void bindArt(ImageView art, ImageView placeholder, Track track) {
        art.setVisibility(View.GONE);
        placeholder.setVisibility(View.VISIBLE);
        if (track == null) return;
        final long tag = track.id;
        art.setTag(tag);
        AlbumArt.loadAsync(art.getContext(), track, bitmap -> {
            if (bitmap == null) return;
            if (art.getTag() instanceof Long && (Long) art.getTag() == tag) {
                art.setImageBitmap(bitmap);
                art.setVisibility(View.VISIBLE);
                placeholder.setVisibility(View.GONE);
            }
        });
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static final class HeaderHolder extends RecyclerView.ViewHolder {
        final TextView text;

        HeaderHolder(View itemView) {
            super(itemView);
            text = (TextView) itemView;
        }
    }

    static final class FavoritesHolder extends RecyclerView.ViewHolder {
        final TextView count;

        FavoritesHolder(View itemView) {
            super(itemView);
            count = itemView.findViewById(R.id.favoritesCount);
        }
    }

    static final class CardHolder extends RecyclerView.ViewHolder {
        final TextView name;
        final TextView count;
        final ImageView cover;
        final ImageView placeholder;
        final ImageButton more;

        CardHolder(View itemView) {
            super(itemView);
            name = itemView.findViewById(R.id.playlistCardName);
            count = itemView.findViewById(R.id.playlistCardCount);
            cover = itemView.findViewById(R.id.playlistCardCover);
            placeholder = itemView.findViewById(R.id.playlistCardPlaceholder);
            more = itemView.findViewById(R.id.playlistCardMore);
        }
    }

    static final class RowHolder extends RecyclerView.ViewHolder {
        final TextView title;
        final TextView subtitle;
        final ImageView art;
        final ImageView placeholder;

        RowHolder(View itemView) {
            super(itemView);
            title = itemView.findViewById(R.id.rowTitle);
            subtitle = itemView.findViewById(R.id.rowSubtitle);
            art = itemView.findViewById(R.id.rowArt);
            placeholder = itemView.findViewById(R.id.rowPlaceholder);
        }
    }
}
