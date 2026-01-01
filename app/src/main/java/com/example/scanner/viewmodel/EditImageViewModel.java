package com.example.scanner.viewmodel;

import android.app.Application;
import android.graphics.Bitmap;
import android.net.Uri;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import com.example.scanner.data.ImageProcessorRepository;
import com.example.scanner.data.ScannerRepository; // Added this
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class EditImageViewModel extends AndroidViewModel {
    private final ImageProcessorRepository imageProcessorRepository;
    private final ScannerRepository scannerRepository; // Added this to handle DB
    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    private final MutableLiveData<Bitmap> _currentBitmap = new MutableLiveData<>();
    public LiveData<Bitmap> currentBitmap = _currentBitmap;

    private final MutableLiveData<Boolean> _isBlackAndWhite = new MutableLiveData<>(false);
    public LiveData<Boolean> isBlackAndWhite = _isBlackAndWhite;

    private final MutableLiveData<Uri> _saveResult = new MutableLiveData<>();
    public LiveData<Uri> saveResult = _saveResult;

    public EditImageViewModel(Application application) {
        super(application);
        imageProcessorRepository = new ImageProcessorRepository(application);
        scannerRepository = new ScannerRepository(application); // Initialize ScannerRepository
    }

    public void setInitialBitmap(Bitmap bitmap) {
        _currentBitmap.setValue(bitmap);
    }

    public void applyFilter(Bitmap original, String type) {
        imageProcessorRepository.applyFilter(original, type, _currentBitmap::postValue);
    }

    public void toggleBlackAndWhite() {
        _isBlackAndWhite.setValue(!_isBlackAndWhite.getValue());
    }

    /**
     * Fixed saveImage method.
     * If docId is 0, it creates a new document.
     * If docId > 0, it updates the existing document.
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
                    // This prevents the "Saving Twice" issue by using the docId correctly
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
        executor.shutdown();
    }
}