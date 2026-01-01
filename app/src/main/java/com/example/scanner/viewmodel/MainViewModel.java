package com.example.scanner.viewmodel;

import android.app.Application;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import com.example.scanner.data.ScannerDatabase;
import com.example.scanner.model.DocumentEntity;
import java.util.List;

/**
 * ViewModel for the main screen, providing a list of all scanned documents.
 * It observes the database for changes and exposes them via LiveData for automatic UI updates.
 */
public class MainViewModel extends AndroidViewModel {
    private final LiveData<List<DocumentEntity>> allDocuments;

    /**
     * Initializes the ViewModel and sets up the observer for all documents.
     * @param application The application context.
     */
    public MainViewModel(Application application) {
        super(application);
        ScannerDatabase db = ScannerDatabase.getInstance(application);
        // Room returns a LiveData that stays "alive" and updates automatically
        allDocuments = db.documentDao().getAllDocuments();
    }

    /**
     * Gets the LiveData list of all documents stored in the database.
     * @return LiveData containing the list of all {@link DocumentEntity} objects.
     */
    public LiveData<List<DocumentEntity>> getAllDocuments() {
        return allDocuments;
    }
}
