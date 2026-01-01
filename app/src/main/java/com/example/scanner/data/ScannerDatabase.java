package com.example.scanner.data;

import android.content.Context;
import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;
import com.example.scanner.model.DocumentEntity;
import com.example.scanner.model.PageEntity;

// 1. Define the entities and version.
// If you change the structure of DocumentEntity or PageEntity, increment the version.
@Database(entities = {DocumentEntity.class, PageEntity.class}, version = 2, exportSchema = false)
public abstract class ScannerDatabase extends RoomDatabase {

    // 2. Define the DAOs
    public abstract DocumentDao documentDao();
    public abstract PageDao pageDao();

    private static volatile ScannerDatabase instance;

    // 3. Singleton pattern to get the database instance
    public static ScannerDatabase getInstance(Context context) {
        if (instance == null) {
            synchronized (ScannerDatabase.class) {
                if (instance == null) {
                    instance = Room.databaseBuilder(
                                    context.getApplicationContext(),
                                    ScannerDatabase.class,
                                    "ScannerBundles.db"
                            )
                            // This handles the "no such column" error by recreating
                            // the table if the schema doesn't match the code.
                            .fallbackToDestructiveMigration()
                            .build();
                }
            }
        }
        return instance;
    }
}