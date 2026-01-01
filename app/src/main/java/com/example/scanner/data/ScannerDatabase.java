package com.example.scanner.data;

import android.content.Context;
import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;
import com.example.scanner.model.DocumentEntity;
import com.example.scanner.model.PageEntity;

/**
 * The Room database for the Scanner application.
 * This class defines the database configuration and serves as the main access point
 * to the persisted data using {@link DocumentDao} and {@link PageDao}.
 *
 * It uses a singleton pattern to ensure only one instance of the database is active.
 * Entities: {@link DocumentEntity}, {@link PageEntity}.
 */
@Database(entities = {DocumentEntity.class, PageEntity.class}, version = 2, exportSchema = false)
public abstract class ScannerDatabase extends RoomDatabase {

    /**
     * Provides access to the Data Access Object (DAO) for documents.
     * @return The {@link DocumentDao} instance.
     */
    public abstract DocumentDao documentDao();

    /**
     * Provides access to the Data Access Object (DAO) for pages.
     * @return The {@link PageDao} instance.
     */
    public abstract PageDao pageDao();

    /** The single instance of the database. */
    private static volatile ScannerDatabase instance;

    /**
     * Returns the singleton instance of the ScannerDatabase.
     * If the instance doesn't exist, it is created using Room's database builder.
     *
     * @param context The application context.
     * @return The singleton instance of {@link ScannerDatabase}.
     */
    public static ScannerDatabase getInstance(Context context) {
        if (instance == null) {
            synchronized (ScannerDatabase.class) {
                if (instance == null) {
                    instance = Room.databaseBuilder(
                                    context.getApplicationContext(),
                                    ScannerDatabase.class,
                                    "ScannerBundles.db"
                            )
                            // Recreates the database if the schema version changes and no migration is provided.
                            .fallbackToDestructiveMigration()
                            .build();
                }
            }
        }
        return instance;
    }
}
