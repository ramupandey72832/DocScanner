package com.example.scanner.viewmodel;

import android.app.Application;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import com.example.scanner.data.ScannerDatabase;
import com.example.scanner.model.DocumentEntity;
import java.util.List;

public class MainViewModel extends AndroidViewModel {
    private final LiveData<List<DocumentEntity>> allDocuments;

    public MainViewModel(Application application) {
        super(application);
        ScannerDatabase db = ScannerDatabase.getInstance(application);
        // Room returns a LiveData that stays "alive" and updates automatically
        allDocuments = db.documentDao().getAllDocuments();
    }

    public LiveData<List<DocumentEntity>> getAllDocuments() {
        return allDocuments;
    }
}