package com.example.scanner.data;

import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.Query;
import com.example.scanner.model.PageEntity;
import java.util.List;

/**
 * Data Access Object (DAO) for the {@link PageEntity} class.
 * This interface defines the database operations for individual document pages.
 */
@Dao
public interface PageDao {

    /**
     * Inserts a new page into the database.
     *
     * @param page The page entity to insert.
     */
    @Insert
    void insert(PageEntity page);

    /**
     * Deletes a specific page from the database.
     *
     * @param page The page entity to delete.
     */
    @Delete
    void delete(PageEntity page);

    /**
     * Retrieves the first page of a document based on its sequence order.
     *
     * @param docId The ID of the document.
     * @return The first page entity for the specified document, or {@code null} if none exists.
     */
    @Query("SELECT * FROM pages WHERE documentId = :docId ORDER BY `order` ASC LIMIT 1")
    PageEntity getFirstPageForDocument(long docId);

    /**
     * Retrieves all image URIs associated with a specific document.
     *
     * @param docId The ID of the document.
     * @return A list of image URIs (as strings) for the document's pages.
     */
    @Query("SELECT imageUri FROM pages WHERE documentId = :docId")
    List<String> getPageUrisForDocument(long docId);

    /**
     * Retrieves the image URI of the first page to be used as a thumbnail for the document.
     *
     * @param docId The ID of the document.
     * @return The URI string of the first page, or {@code null} if no pages are found.
     */
    @Query("SELECT imageUri FROM pages WHERE documentId = :docId ORDER BY id ASC LIMIT 1")
    String getThumbnailPath(long docId);

    /**
     * Retrieves all pages belonging to a specific document, sorted by their display order.
     *
     * @param docId The ID of the document.
     * @return A list of {@link PageEntity} objects for the document.
     */
    @Query("SELECT * FROM pages WHERE documentId = :docId ORDER BY `order` ASC")
    List<PageEntity> getPagesForDocument(long docId);

    /**
     * Deletes all pages associated with a specific document.
     *
     * @param docId The ID of the document whose pages should be removed.
     */
    @Query("DELETE FROM pages WHERE documentId = :docId")
    void deletePagesForDocument(long docId);
}
