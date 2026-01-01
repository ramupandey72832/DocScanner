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

/**
 * Data Access Object (DAO) for the {@link DocumentEntity} class.
 * Provides methods for performing CRUD operations on the documents table in the database.
 */
@Dao
public interface DocumentDao {

    /**
     * Inserts a new document into the database.
     *
     * @param document The document entity to insert.
     * @return The long ID of the newly created row, which is required
     * to link pages to this document.
     */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    long insert(DocumentEntity document);

    /**
     * Updates an existing document in the database.
     *
     * @param document The document entity with updated information.
     */
    @Update
    void update(DocumentEntity document);

    /**
     * Deletes a document from the database.
     *
     * @param document The document entity to delete.
     */
    @Delete
    void delete(DocumentEntity document);

    /**
     * Returns all documents ordered by the newest first.
     * Using LiveData ensures the UI refreshes automatically
     * as soon as a new document is saved.
     *
     * @return A LiveData list of all documents.
     */
    @Query("SELECT * FROM documents ORDER BY createdAt DESC")
    LiveData<List<DocumentEntity>> getAllDocuments();

    /**
     * Retrieves a specific document by its unique ID.
     *
     * @param id The ID of the document to retrieve.
     * @return The document entity matching the ID.
     */
    @Query("SELECT * FROM documents WHERE id = :id")
    DocumentEntity getDocumentById(long id);

    /**
     * Searches for documents whose names match the provided query.
     * Useful for search functionality in the main activity.
     *
     * @param query The search query (e.g., "%name%").
     * @return A LiveData list of documents matching the search criteria.
     */
    @Query("SELECT * FROM documents WHERE name LIKE :query ORDER BY createdAt DESC")
    LiveData<List<DocumentEntity>> searchDocuments(String query);

    /**
     * Deletes all documents from the documents table.
     */
    @Query("DELETE FROM documents")
    void deleteAll();

    /**
     * Updates the name and creation timestamp of a specific document.
     *
     * @param docId The ID of the document to update.
     * @param name  The new name for the document.
     * @param date  The new creation timestamp.
     */
    @Query("UPDATE documents SET name = :name, createdAt = :date WHERE id = :docId")
    void updateNameAndDate(long docId, String name, long date);

    /**
     * Deletes all pages associated with a specific document ID.
     * This is typically used when a document is being deleted or reset.
     *
     * @param docId The ID of the document whose pages should be deleted.
     */
    @Query("DELETE FROM pages WHERE documentId = :docId")
    void deletePagesForDocument(long docId);
}
