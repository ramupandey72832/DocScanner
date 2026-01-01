package com.example.scanner.model;

import android.net.Uri;

public class DocumentModel {
    public int id;
    public String name;
    public String date;
    public String thumbnailUri;
    public String size; // This will store the formatted string like "1.2 MB"

    public DocumentModel(int id, String name, String date, String thumbnailUri, String size) {
        this.id = id;
        this.name = name;
        this.date = date;
        this.thumbnailUri = thumbnailUri;
        this.size = size; // Assign the size here
    }
}