package com.example.foundit;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.ImageView;
import com.bumptech.glide.Glide;
import java.io.File;
import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;
import java.util.List;

public class ItemAdapter extends RecyclerView.Adapter<ItemAdapter.ViewHolder> {

    public interface OnItemClickListener {
        void onItemClick(Item item);
    }

    private List<Item> items;
    private final OnItemClickListener listener;

    public ItemAdapter(List<Item> items, OnItemClickListener listener) {
        this.items = items;
        this.listener = listener;
    }

    public void setItems(List<Item> newItems) {
        this.items = newItems;
        notifyDataSetChanged();
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        TextView tvName, tvType, tvLocation, tvDate;
        ImageView ivThumb;

        public ViewHolder(View itemView) {
            super(itemView);
            tvName = itemView.findViewById(R.id.tvName);
            tvType = itemView.findViewById(R.id.tvType);
            tvLocation = itemView.findViewById(R.id.tvLocation);
            tvDate = itemView.findViewById(R.id.tvDate);
            ivThumb = itemView.findViewById(R.id.ivThumb);
        }
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_row, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Item item = items.get(position);
        holder.tvName.setText(item.getName());
        holder.tvLocation.setText("📍 " + item.getLocation());
        holder.tvDate.setText(item.getDate());

        if ("LOST".equals(item.getType())) {
            holder.tvType.setText(item.isReturned() ? "Lost · Returned ✓" : "Lost");
            holder.tvType.setBackgroundResource(R.drawable.badge_lost);
            holder.tvType.setTextColor(
                    ContextCompat.getColor(holder.itemView.getContext(), R.color.lost_text));
        } else {
            holder.tvType.setText(item.isReturned() ? "Found · Returned ✓" : "Found");
            holder.tvType.setBackgroundResource(R.drawable.badge_found);
            holder.tvType.setTextColor(
                    ContextCompat.getColor(holder.itemView.getContext(), R.color.found_text));
        }

        String photo = item.getPhoto();
        if (photo != null && new File(photo).exists()) {
            holder.ivThumb.setVisibility(View.VISIBLE);
            Glide.with(holder.itemView)
                    .load(new File(photo))
                    .centerCrop()
                    .into(holder.ivThumb);
        } else {
            Glide.with(holder.itemView).clear(holder.ivThumb);
            holder.ivThumb.setVisibility(View.GONE);
        }
        holder.itemView.setAlpha(item.isReturned() ? 0.6f : 1f);

        holder.itemView.setOnClickListener(v -> listener.onItemClick(item));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }
}
