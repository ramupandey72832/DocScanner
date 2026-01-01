package com.example.scanner.model;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "documents")
public class DocumentEntity {
    @PrimaryKey(autoGenerate = true)
    private long id;

    private String name;
    private long createdAt;

    // Getters and Setters
    public long getId() { return id; }
    public void setId(long id) { this.id = id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public long getCreatedAt() { return createdAt; }
    public void setCreatedAt(long createdAt) { this.createdAt = createdAt; }

    public DocumentEntity() {
    }

    // Ensure this constructor exists
    public DocumentEntity(String name, long createdAt) {
        this.name = name;
        this.createdAt = createdAt;
    }
}