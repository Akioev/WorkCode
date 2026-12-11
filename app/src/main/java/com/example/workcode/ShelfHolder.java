package com.example.workcode;

import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.card.MaterialCardView;

/** Держатель карточки полки. */
final class ShelfHolder extends RecyclerView.ViewHolder {
    final MaterialCardView card;
    final ImageView art;
    final ImageView placeholder;
    final TextView overlay;
    final View overlayBar;
    final View scrim;
    final TextView title;
    final TextView subtitle;

    ShelfHolder(View itemView) {
        super(itemView);
        card = itemView.findViewById(R.id.shelfCard);
        art = itemView.findViewById(R.id.shelfArt);
        placeholder = itemView.findViewById(R.id.shelfPlaceholder);
        overlay = itemView.findViewById(R.id.shelfOverlayTitle);
        overlayBar = itemView.findViewById(R.id.shelfOverlayBar);
        scrim = itemView.findViewById(R.id.shelfScrim);
        title = itemView.findViewById(R.id.shelfTitle);
        subtitle = itemView.findViewById(R.id.shelfSubtitle);
    }
}
