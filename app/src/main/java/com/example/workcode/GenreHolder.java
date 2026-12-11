package com.example.workcode;

import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.recyclerview.widget.RecyclerView;

/** Держатель карточки жанра. */
final class GenreHolder extends RecyclerView.ViewHolder {
    final TextView name;
    final ImageView icon;
    final View background;

    GenreHolder(View itemView) {
        super(itemView);
        name = itemView.findViewById(R.id.genreName);
        icon = itemView.findViewById(R.id.genreIcon);
        background = itemView.findViewById(R.id.genreBackground);
    }
}
