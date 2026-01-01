package com.example.scanner;

import android.net.Uri;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import java.util.List;

public class PageAdapter extends RecyclerView.Adapter<PageAdapter.PageViewHolder> {

    private List<Uri> pages;
    private final OnPageClickListener listener;

    // Interface for MVVM compliance
    public interface OnPageClickListener {
        void onPageClick(Uri uri, int position);
    }

    public PageAdapter(List<Uri> pages, OnPageClickListener listener) {
        this.pages = pages;
        this.listener = listener;
    }


    @NonNull
    @Override
    public PageViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        // Inflate the item layout (item_document_page.xml)
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_document_page, parent, false);
        return new PageViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull PageViewHolder holder, int position) {
        Uri imageUri = pages.get(position);

        // Set the image
        holder.ivPage.setImageURI(imageUri);

        // Set the index (starting from 1)
        holder.tvIndex.setText(String.valueOf(position + 1));

        // Optional: Set a placeholder date or actual file date
        holder.tvDate.setText("Page " + (position + 1));
        holder.itemView.setOnClickListener(v -> {
            if (listener != null) listener.onPageClick(imageUri, position);
        });
    }

    @Override
    public int getItemCount() {
        return pages.size();
    }

    // Add this method to handle data updates from the ViewModel/LiveData
    public void updateList(List<Uri> newPages) {
        this.pages = newPages;
        notifyDataSetChanged();
    }

    public static class PageViewHolder extends RecyclerView.ViewHolder {
        ImageView ivPage;
        TextView tvIndex, tvDate;

        public PageViewHolder(@NonNull View itemView) {
            super(itemView);
            ivPage = itemView.findViewById(R.id.ivPage);
            tvIndex = itemView.findViewById(R.id.tvIndex);
            tvDate = itemView.findViewById(R.id.tvDate);
        }
    }
}