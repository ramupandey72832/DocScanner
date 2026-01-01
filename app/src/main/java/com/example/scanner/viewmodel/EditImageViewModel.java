package com.example.scanner.viewmodel;

import android.app.Application;
import android.graphics.Bitmap;
import android.net.Uri;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import com.example.scanner.data.ImageProcessorRepository;
import com.example.scanner.data.ScannerRepository;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * ViewModel for the image editing screen.
 * It provides functionality for applying filters, toggling image modes, and saving processed images.
 */
public class EditImageViewModel extends AndroidViewModel {
    private final ImageProcessorRepository imageProcessorRepository;
    private final ScannerRepository scannerRepository;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    private final MutableLiveData<Bitmap> _currentBitmap = new MutableLiveData<>();
    /** LiveData containing the current bitmap being edited. */
    public LiveData<Bitmap> currentBitmap = _currentBitmap;

    private final MutableLiveData<Boolean> _isBlackAndWhite = new MutableLiveData<>(false);
    /** LiveData tracking whether the image is currently in black and white mode. */
    public LiveData<Boolean> isBlackAndWhite = _isBlackAndWhite;

    private final MutableLiveData<Uri> _saveResult = new MutableLiveData<>();
    /** LiveData containing the URI of the saved image after processing is complete. */
    public LiveData<Uri> saveResult = _saveResult;

    /**
     * Initializes the ViewModel with necessary repositories.
     * @param application The application context.
     */
    public EditImageViewModel(Application application) {
        super(application);
        imageProcessorRepository = new ImageProcessorRepository(application);
        scannerRepository = new ScannerRepository(application);
    }

    /**
     * Sets the initial bitmap to be edited.
     * @param bitmap The initial bitmap.
     */
    public void setInitialBitmap(Bitmap bitmap) {
        _currentBitmap.setValue(bitmap);
    }

    /**
     * Applies a specific filter type to the original bitmap.
     * @param original The original bitmap to process.
     * @param type     The type of filter (e.g., "photo", "docs", "clear").
     */
    public void applyFilter(Bitmap original, String type) {
        imageProcessorRepository.applyFilter(original, type, _currentBitmap::postValue);
    }

    /**
     * Toggles the black and white status of the image.
     */
    public void toggleBlackAndWhite() {
        _isBlackAndWhite.setValue(!_isBlackAndWhite.getValue());
    }

    /**
     * Saves the processed bitmap to a file and updates the database record.
     * If {@code docId} is 0, a new document is created; otherwise, the existing document is updated.
     *
     * @param bitmap The bitmap to save.
     * @param docId  The ID of the document (0 for new, >0 for update).
     */
    public void saveImage(Bitmap bitmap, long docId) {
        executor.execute(() -> {
            try {
                // 1. Save the physical bitmap file first
                Uri uri = imageProcessorRepository.saveBitmapToFile(bitmap);

                if (uri != null) {
                    List<Uri> uris = new ArrayList<>();
                    uris.add(uri);

                    // 2. Use ScannerRepository to handle the Database logic
                    scannerRepository.saveOrUpdateDocument(
                            (int) docId,
                            "Scanned Doc",
                            String.valueOf(System.currentTimeMillis()),
                            uris,
                            () -> _saveResult.postValue(uri)
                    );
                }
            } catch (Exception e) {
                e.printStackTrace();
                _saveResult.postValue(null);
            }
        });
    }

    @Override
    protected void onCleared() {
        super.onCleared();
        executor.shutdown(); // Clean up threads when ViewModel is destroyed
    }
}
