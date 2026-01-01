package com.example.scanner.viewmodel;

import android.app.Application;
import android.net.Uri;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import com.example.scanner.data.ScannerRepository;
import java.util.ArrayList;
import java.util.List;

/**
 * ViewModel for managing the state and data operations of a specific document's details.
 * It handles page management, document persistence, and PDF exportation.
 */
public class DocumentViewModel extends AndroidViewModel {
    private final ScannerRepository repository;

    private final MutableLiveData<List<Uri>> _pageList = new MutableLiveData<>(new ArrayList<>());
    /** LiveData containing the list of image URIs for the document's pages. */
    public LiveData<List<Uri>> pageList = _pageList;

    private final MutableLiveData<Uri> _pdfExportResult = new MutableLiveData<>();
    /** LiveData containing the result URI of the PDF export operation. */
    public LiveData<Uri> pdfExportResult = _pdfExportResult;

    /**
     * Initializes the ViewModel with the application context and repository.
     * @param application The application context.
     */
    public DocumentViewModel(Application application) {
        super(application);
        repository = new ScannerRepository(application);
    }

    /**
     * Exports the current list of pages to a PDF file.
     * The result is posted to {@link #pdfExportResult}.
     *
     * @param context The context used for PDF generation.
     * @param name    The name of the PDF file to be created.
     */
    public void exportToPdf(android.content.Context context, String name) {
        List<Uri> currentPages = pageList.getValue();
        if (currentPages != null && !currentPages.isEmpty()) {
            repository.generatePdf(context, currentPages, name, _pdfExportResult::postValue);
        }
    }

    /**
     * Loads the pages of a specific document from the database.
     * @param docId The ID of the document to load.
     */
    public void loadPages(int docId) {
        repository.loadDocumentPages(docId, uris -> _pageList.postValue(uris));
    }

    /**
     * Adds a list of new page URIs to the current page list.
     * @param newPages The list of URIs to add.
     */
    public void addPages(List<Uri> newPages) {
        List<Uri> current = new ArrayList<>(_pageList.getValue());
        current.addAll(newPages);
        _pageList.setValue(current);
    }

    /**
     * Saves or updates the document and its pages in the database.
     *
     * @param docId      The document ID (0 for new, >0 for update).
     * @param name       The name of the document.
     * @param date       The creation date or timestamp.
     * @param onComplete Callback to execute after the save operation is finished.
     */
    public void saveDocument(int docId, String name, String date, Runnable onComplete) {
        repository.saveOrUpdateDocument(docId, name, date, _pageList.getValue(), onComplete);
    }
}
