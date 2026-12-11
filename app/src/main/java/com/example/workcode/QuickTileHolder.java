package com.example.workcode;

import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.recyclerview.widget.RecyclerView;

/** Держатель плитки быстрого доступа. */
final class QuickTileHolder extends RecyclerView.ViewHolder {
    final ImageView icon;
    final View artCard;
    final ImageView art;
    final TextView title;

    QuickTileHolder(View itemView) {
        super(itemView);
        icon = itemView.findViewById(R.id.tileIcon);
        artCard = itemView.findViewById(R.id.tileArtCard);
        art = itemView.findViewById(R.id.tileArt);
        title = itemView.findViewById(R.id.tileTitle);
    }
}
