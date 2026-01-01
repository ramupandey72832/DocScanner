package com.example.scanner.data;

import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.Query;
import com.example.scanner.model.PageEntity;
import java.util.List;

@Dao
public interface PageDao {
    @Insert
    void insert(PageEntity page);

    @Delete
    void delete(PageEntity page);

    // ADD THIS METHOD BELOW
    @Query("SELECT * FROM pages WHERE documentId = :docId ORDER BY `order` ASC LIMIT 1")
    PageEntity getFirstPageForDocument(long docId);

    // Change your query to use 'imageUri' (or whatever your Entity field is called)
    // instead of 'image_data'
    @Query("SELECT imageUri FROM pages WHERE documentId = :docId")
    List<String> getPageUrisForDocument(long docId);

    // This replaces the manual "SELECT image_data..." query
    @Query("SELECT imageUri FROM pages WHERE documentId = :docId ORDER BY id ASC LIMIT 1")
    String getThumbnailPath(long docId);

    @Query("SELECT * FROM pages WHERE documentId = :docId ORDER BY `order` ASC")
    List<PageEntity> getPagesForDocument(long docId);

    @Query("DELETE FROM pages WHERE documentId = :docId")
    void deletePagesForDocument(long docId);
}