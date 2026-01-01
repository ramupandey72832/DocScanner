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

public class DocumentAdapter extends RecyclerView.Adapter<DocumentAdapter.ViewHolder> {

    private List<DocumentModel> documentList;
    private final OnDocumentActionListener actionListener;

    // MVVM Interface: The Activity will implement this to handle logic
    public interface OnDocumentActionListener {
        void onDocumentClick(DocumentModel doc);
        void onMenuAction(DocumentModel doc, int menuItemId);
    }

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

    public static class ViewHolder extends RecyclerView.ViewHolder {
        TextView tvName, tvDate, tvDocSize;
        ImageView ivThumb;
        ImageButton btnMenu;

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