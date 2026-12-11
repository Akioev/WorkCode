package com.example.workcode;

import android.view.View;
import android.widget.LinearLayout;

import androidx.recyclerview.widget.RecyclerView;

/** Держатель колонки станции. */
final class StationHolder extends RecyclerView.ViewHolder {
    final LinearLayout rows;

    StationHolder(View itemView) {
        super(itemView);
        rows = itemView.findViewById(R.id.stationRows);
    }
}
