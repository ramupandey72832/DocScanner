package com.example.scanner;

import android.graphics.Color;
import android.net.Uri;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.widget.PopupMenu;
import androidx.recyclerview.widget.RecyclerView;

import com.example.scanner.model.DocumentModel;

import java.util.List;

/**
 * Adapter for displaying a list of documents in a RecyclerView.
 * It handles binding document data to views and reporting user interactions via a listener.
 */
public class DocumentAdapter extends RecyclerView.Adapter<DocumentAdapter.ViewHolder> {

    private List<DocumentModel> documentList;
    private final OnDocumentActionListener actionListener;

    /**
     * Interface definition for callbacks to be invoked when document actions are performed.
     * The Activity or Fragment implementing this will handle the business logic.
     */
    public interface OnDocumentActionListener {
        /**
         * Called when a document item is clicked.
         * @param doc The document model associated with the clicked item.
         */
        void onDocumentClick(DocumentModel doc);

        /**
         * Called when a menu item for a document is selected.
         * @param doc        The document model associated with the menu.
         * @param menuItemId The ID of the selected menu item.
         */
        void onMenuAction(DocumentModel doc, int menuItemId);
    }

    /**
     * Constructs a new DocumentAdapter.
     *
     * @param documentList The list of documents to display.
     * @param listener     The listener for document actions.
     */
    public DocumentAdapter(List<DocumentModel> documentList, OnDocumentActionListener listener) {
        this.documentList = documentList;
        this.actionListener = listener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_document, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        DocumentModel doc = documentList.get(position);

        // 1. Bind Data
        holder.tvName.setText(doc.name);
        holder.tvDate.setText(doc.date);
        holder.tvName.setTextColor(Color.WHITE);
        holder.tvDocSize.setText(doc.size != null ? doc.size : "0 B");

        if (doc.thumbnailUri != null) {
            try {
                holder.ivThumb.setImageURI(Uri.parse(doc.thumbnailUri));
            } catch (Exception e) {
                holder.ivThumb.setImageResource(android.R.drawable.ic_menu_gallery);
            }
        } else {
            holder.ivThumb.setImageResource(android.R.drawable.ic_menu_gallery);
        }

        // 2. Report Clicks to Listener (MVVM Pattern)
        holder.itemView.setOnClickListener(v -> actionListener.onDocumentClick(doc));
        holder.btnMenu.setOnClickListener(v -> showPopupMenu(v, doc));
    }

    /**
     * Displays a popup menu for a document item.
     *
     * @param view The anchor view for the popup menu.
     * @param doc  The document model associated with the menu.
     */
    private void showPopupMenu(View view, DocumentModel doc) {
        PopupMenu popup = new PopupMenu(view.getContext(), view);
        popup.getMenuInflater().inflate(R.menu.item_mainactivity_doc_menu, popup.getMenu());

        // Force icons to show (Reflection)
        try {
            java.lang.reflect.Field field = popup.getClass().getDeclaredField("mPopup");
            field.setAccessible(true);
            Object menuPopupHelper = field.get(popup);
            menuPopupHelper.getClass()
                    .getDeclaredMethod("setForceShowIcon", boolean.class)
                    .invoke(menuPopupHelper, true);
        } catch (Exception ignored) {}

        popup.setOnMenuItemClickListener(item -> {
            // Pass the action back to the Activity/ViewModel
            actionListener.onMenuAction(doc, item.getItemId());
            return true;
        });
        popup.show();
    }

    @Override
    public int getItemCount() {
        return documentList.size();
    }

    /**
     * ViewHolder class for document items.
     */
    public static class ViewHolder extends RecyclerView.ViewHolder {
        /** TextView displaying the document name. */
        TextView tvName;
        /** TextView displaying the document creation date. */
        TextView tvDate;
        /** TextView displaying the document file size. */
        TextView tvDocSize;
        /** ImageView displaying the document thumbnail. */
        ImageView ivThumb;
        /** ImageButton for opening the document's action menu. */
        ImageButton btnMenu;

        /**
         * Initializes the ViewHolder by finding the views in the layout.
         * @param itemView The root view of the item layout.
         */
        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            tvName = itemView.findViewById(R.id.tvDocName);
            tvDate = itemView.findViewById(R.id.tvDocDate);
            ivThumb = itemView.findViewById(R.id.ivDocThumb);
            tvDocSize = itemView.findViewById(R.id.tvDocSize);
            btnMenu = itemView.findViewById(R.id.btnMenu);
        }
    }
}
