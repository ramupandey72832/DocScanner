package com.example.scanner.model;

import android.net.Uri;

/**
 * A UI model class representing a document for display in the application's list views.
 * This class aggregates document metadata and its thumbnail URI for efficient UI rendering.
 */
public class DocumentModel {
    /** The unique identifier of the document. */
    public int id;

    /** The name assigned to the document. */
    public String name;

    /** The formatted date string representing when the document was created. */
    public String date;

    /** The string URI of the document's thumbnail image. */
    public String thumbnailUri;

    /** The formatted string representing the document's file size (e.g., "1.2 MB"). */
    public String size; // This will store the formatted string like "1.2 MB"

    /**
     * Constructs a new DocumentModel with the specified details.
     *
     * @param id           The unique identifier of the document.
     * @param name         The name of the document.
     * @param date         The formatted date string.
     * @param thumbnailUri The URI string for the thumbnail image.
     * @param size         The formatted size string.
     */
    public DocumentModel(int id, String name, String date, String thumbnailUri, String size) {
        this.id = id;
        this.name = name;
        this.date = date;
        this.thumbnailUri = thumbnailUri;
        this.size = size; // Assign the size here
    }
}
