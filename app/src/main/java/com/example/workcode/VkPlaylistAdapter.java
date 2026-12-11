package com.example.workcode;

import android.graphics.Bitmap;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

/** Сетка плейлистов VK Музыки в «Онлайн». */
final class VkPlaylistAdapter extends RecyclerView.Adapter<VkPlaylistAdapter.Holder> {

    private final List<VkPlaylist> items = new ArrayList<>();
    private final VkPlaylistClick onClick;

    VkPlaylistAdapter(VkPlaylistClick onClick) {
        this.onClick = onClick;
    }

    void setItems(List<VkPlaylist> playlists) {
        items.clear();
        if (playlists != null) items.addAll(playlists);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_vk_playlist, parent, false);
        return new Holder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, int position) {
        VkPlaylist playlist = items.get(position);
        holder.title.setText(playlist.title);
        holder.count.setText(playlist.count + " " + PlaylistFragment.countWord(playlist.count));

        // Обложка грузится по URL; строка могла быть переиспользована под другой плейлист.
        holder.cover.setImageDrawable(null);
        holder.cover.setTag(playlist.coverUrl);
        if (!playlist.coverUrl.isEmpty()) {
            AlbumArt.loadUrlAsync(playlist.coverUrl, bitmap -> {
                if (holder.cover.getTag() instanceof String
                        && holder.cover.getTag().equals(playlist.coverUrl)) {
                    holder.cover.setImageBitmap(bitmap);
                }
            });
        }

        holder.itemView.setOnClickListener(v -> {
            int pos = holder.getAdapterPosition();
            if (pos != RecyclerView.NO_POSITION) onClick.onClick(items.get(pos));
        });
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static final class Holder extends RecyclerView.ViewHolder {
        final TextView title;
        final TextView count;
        final ImageView cover;

        Holder(View itemView) {
            super(itemView);
            title = itemView.findViewById(R.id.vkPlaylistTitle);
            count = itemView.findViewById(R.id.vkPlaylistCount);
            cover = itemView.findViewById(R.id.vkPlaylistCover);
        }
    }
}
