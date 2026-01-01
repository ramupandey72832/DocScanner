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

/**
 * Adapter for displaying document pages in a RecyclerView.
 * This adapter manages a list of image URIs and handles binding them to the UI
 * for display in a grid or list format.
 */
public class PageAdapter extends RecyclerView.Adapter<PageAdapter.PageViewHolder> {

    private List<Uri> pages;
    private final OnPageClickListener listener;

    /**
     * Interface for handling clicks on individual pages, ensuring MVVM compliance.
     */
    public interface OnPageClickListener {
        /**
         * Called when a page item is clicked.
         * @param uri      The URI of the clicked page image.
         * @param position The position of the page in the adapter.
         */
        void onPageClick(Uri uri, int position);
    }

    /**
     * Constructs a new PageAdapter.
     * @param pages    The initial list of page URIs.
     * @param listener The listener for page click events.
     */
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

        // Set a placeholder title
        holder.tvDate.setText("Page " + (position + 1));
        
        holder.itemView.setOnClickListener(v -> {
            if (listener != null) listener.onPageClick(imageUri, position);
        });
    }

    @Override
    public int getItemCount() {
        return pages.size();
    }

    /**
     * Updates the data list and refreshes the adapter.
     * This is typically called from the ViewModel when LiveData changes.
     * @param newPages The new list of page URIs.
     */
    public void updateList(List<Uri> newPages) {
        this.pages = newPages;
        notifyDataSetChanged();
    }

    /**
     * ViewHolder for page items, containing image and metadata views.
     */
    public static class PageViewHolder extends RecyclerView.ViewHolder {
        /** ImageView displaying the page content. */
        ImageView ivPage;
        /** TextView displaying the page index. */
        TextView tvIndex;
        /** TextView displaying a descriptive label for the page. */
        TextView tvDate;

        /**
         * Initializes the ViewHolder by finding the relevant views.
         * @param itemView The root view of the item layout.
         */
        public PageViewHolder(@NonNull View itemView) {
            super(itemView);
            ivPage = itemView.findViewById(R.id.ivPage);
            tvIndex = itemView.findViewById(R.id.tvIndex);
            tvDate = itemView.findViewById(R.id.tvDate);
        }
    }
}
