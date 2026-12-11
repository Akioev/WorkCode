package com.example.workcode;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

/** Очередь воспроизведения: текущий трек подсвечен жёлтым. */
final class QueueAdapter extends RecyclerView.Adapter<QueueAdapter.Holder> {

    private final List<String> items;
    private final int current;
    private final TrackClick onClick;

    QueueAdapter(List<String> items, int current, TrackClick onClick) {
        this.items = items;
        this.current = current;
        this.onClick = onClick;
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_text_row, parent, false);
        return new Holder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, int position) {
        holder.text.setText(items.get(position));
        boolean active = position == current;
        holder.text.setTextColor(holder.itemView.getContext()
                .getColor(active ? R.color.accent : R.color.text));
        holder.itemView.setOnClickListener(v -> {
            int pos = holder.getAdapterPosition();
            if (pos != RecyclerView.NO_POSITION) onClick.onClick(pos);
        });
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static final class Holder extends RecyclerView.ViewHolder {
        final TextView text;

        Holder(View itemView) {
            super(itemView);
            text = itemView.findViewById(R.id.rowText);
        }
    }
}
