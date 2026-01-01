package com.example.scanner.viewmodel;

import android.app.Application;
import android.net.Uri;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import com.example.scanner.data.ScannerRepository;
import java.util.ArrayList;
import java.util.List;

public class DocumentViewModel extends AndroidViewModel {
    private final ScannerRepository repository;
    private final MutableLiveData<List<Uri>> _pageList = new MutableLiveData<>(new ArrayList<>());
    public LiveData<List<Uri>> pageList = _pageList;
    private final MutableLiveData<Uri> _pdfExportResult = new MutableLiveData<>();
    public LiveData<Uri> pdfExportResult = _pdfExportResult;

    public DocumentViewModel(Application application) {
        super(application);
        repository = new ScannerRepository(application);
    }
    // Add to DocumentDetailViewModel.java


    public void exportToPdf(android.content.Context context, String name) {
        List<Uri> currentPages = pageList.getValue();
        if (currentPages != null && !currentPages.isEmpty()) {
            repository.generatePdf(context, currentPages, name, _pdfExportResult::postValue);
        }
    }

    public void loadPages(int docId) {
        repository.loadDocumentPages(docId, uris -> _pageList.postValue(uris));
    }

    public void addPages(List<Uri> newPages) {
        List<Uri> current = new ArrayList<>(_pageList.getValue());
        current.addAll(newPages);
        _pageList.setValue(current);
    }

    public void saveDocument(int docId, String name, String date, Runnable onComplete) {
        repository.saveOrUpdateDocument(docId, name, date, _pageList.getValue(), onComplete);
    }
}