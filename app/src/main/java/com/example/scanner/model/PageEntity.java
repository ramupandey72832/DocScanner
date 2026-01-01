package com.example.scanner.model;

import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Index;
import androidx.room.PrimaryKey;

// We link PageEntity to DocumentEntity so that if a document is deleted,
// its pages are also deleted (onDelete = ForeignKey.CASCADE)
@Entity(
        tableName = "pages",
        foreignKeys = @ForeignKey(
                entity = DocumentEntity.class,
                parentColumns = "id",
                childColumns = "documentId",
                onDelete = ForeignKey.CASCADE
        ),
        indices = {@Index("documentId")}
)
public class PageEntity {
    @PrimaryKey(autoGenerate = true)
    private long id;

    private long documentId;
    private String imageUri;
    private int order;

    // ADD THIS CONSTRUCTOR
    public PageEntity(long documentId, String imageUri, int order) {
        this.documentId = documentId;
        this.imageUri = imageUri;
        this.order = order;
    }

    // Getters and Setters
    public long getId() { return id; }
    public void setId(long id) { this.id = id; }

    public long getDocumentId() { return documentId; }
    public void setDocumentId(long documentId) { this.documentId = documentId; }

    public String getImageUri() { return imageUri; }
    public void setImageUri(String imageUri) { this.imageUri = imageUri; }

    public int getOrder() { return order; }
    public void setOrder(int order) { this.order = order; }
}