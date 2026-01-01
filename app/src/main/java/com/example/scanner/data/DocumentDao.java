package com.example.scanner.data;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import androidx.room.Update;

import com.example.scanner.model.DocumentEntity;

import java.util.List;

@Dao
public interface DocumentDao {

    /**
     * Inserts a new document.
     * Returns the long ID of the newly created row, which is required
     * by the Repository to link pages to this document.
     */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    long insert(DocumentEntity document);

    @Update
    void update(DocumentEntity document);

    @Delete
    void delete(DocumentEntity document);

    /**
     * Returns all documents ordered by the newest first.
     * Using LiveData ensures MainActivity refreshes automatically
     * as soon as a new document is saved in EditImageActivity.
     */
    @Query("SELECT * FROM documents ORDER BY createdAt DESC")
    LiveData<List<DocumentEntity>> getAllDocuments();

    /**
     * Retrieves a specific document by its ID.
     */
    @Query("SELECT * FROM documents WHERE id = :id")
    DocumentEntity getDocumentById(long id);

    /**
     * Optional: Search documents by name.
     * Useful if you add a search bar to your MainActivity later.
     */
    @Query("SELECT * FROM documents WHERE name LIKE :query ORDER BY createdAt DESC")
    LiveData<List<DocumentEntity>> searchDocuments(String query);

    /**
     * Optional: Deletes all documents.
     */
    @Query("DELETE FROM documents")
    void deleteAll();

    @Query("UPDATE documents SET name = :name, createdAt = :date WHERE id = :docId")
    void updateNameAndDate(long docId, String name, long date);

    @Query("DELETE FROM pages WHERE documentId = :docId")
    void deletePagesForDocument(long docId);
}