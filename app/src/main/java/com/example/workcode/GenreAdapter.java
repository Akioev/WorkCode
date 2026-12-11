package com.example.workcode;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

/** Сетка жанров в обзоре «Поиска». */
final class GenreAdapter extends RecyclerView.Adapter<GenreHolder> {

    private final TrackClick onClick;

    GenreAdapter(TrackClick onClick) {
        this.onClick = onClick;
    }

    @NonNull
    @Override
    public GenreHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_genre_card, parent, false);
        return new GenreHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull GenreHolder holder, int position) {
        holder.name.setText(Genres.name(position));
        holder.icon.setImageResource(Genres.icon(position));
        // Свой тёмный градиент у каждого жанра.
        android.graphics.drawable.GradientDrawable gradient =
                new android.graphics.drawable.GradientDrawable(
                        android.graphics.drawable.GradientDrawable.Orientation.TL_BR,
                        new int[]{Genres.colorStart(position), Genres.colorEnd(position)});
        gradient.setCornerRadius(holder.itemView.getResources().getDisplayMetrics().density * 14f);
        holder.background.setBackground(gradient);
        holder.itemView.setOnClickListener(v -> {
            int pos = holder.getAdapterPosition();
            if (pos != RecyclerView.NO_POSITION) onClick.onClick(pos);
        });
    }

    @Override
    public int getItemCount() {
        return Genres.count();
    }
}
