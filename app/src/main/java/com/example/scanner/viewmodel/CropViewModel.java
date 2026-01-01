package com.example.scanner.viewmodel;

import android.app.Application;
import android.graphics.Bitmap;
import android.graphics.PointF;
import android.net.Uri;

import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.example.scanner.data.CropRepository;

import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * ViewModel responsible for managing the state and logic of the image cropping screen.
 * It handles the processing of bitmaps, managing crop points, and saving the results.
 */
public class CropViewModel extends AndroidViewModel {
    private final CropRepository repository;
    /** Executor service to handle background image processing tasks. */
    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    private final MutableLiveData<Bitmap> _originalBitmap = new MutableLiveData<>();
    /** LiveData containing the original bitmap to be cropped. */
    public LiveData<Bitmap> originalBitmap = _originalBitmap;

    private final MutableLiveData<Uri> _cropResultUri = new MutableLiveData<>();
    /** LiveData containing the URI of the cropped image saved in cache. */
    public LiveData<Uri> cropResultUri = _cropResultUri;

    private final MutableLiveData<List<PointF>> _cropPoints = new MutableLiveData<>();
    /**
     * Gets the current crop points.
     * @return LiveData containing the list of points defining the crop area.
     */
    public LiveData<List<PointF>> getCropPoints() { return _cropPoints; }

    /**
     * Updates the crop points based on user interaction.
     * @param points The new list of points.
     */
    public void updatePoints(List<PointF> points) {
        _cropPoints.setValue(points);
    }

    /**
     * Initializes the ViewModel with the application context and repository.
     * @param application The application context.
     */
    public CropViewModel(Application application) {
        super(application);
        repository = new CropRepository(application);
    }

    /**
     * Sets the original bitmap to be cropped.
     * @param bitmap The bitmap to set.
     */
    public void setBitmap(Bitmap bitmap) {
        _originalBitmap.setValue(bitmap);
    }

    /**
     * Processes the crop operation asynchronously and saves the result to a temporary file.
     * The result URI is then posted to {@link #cropResultUri}.
     *
     * @param points     The points defining the crop area.
     * @param viewWidth  The width of the view where points were defined.
     * @param viewHeight The height of the view where points were defined.
     */
    public void processCrop(List<PointF> points, int viewWidth, int viewHeight) {
        executor.execute(() -> {
            Bitmap cropped = repository.cropImage(_originalBitmap.getValue(), points, viewWidth, viewHeight);
            Uri tempUri = repository.saveToCache(cropped);
            _cropResultUri.postValue(tempUri);
        });
    }

    @Override
    protected void onCleared() {
        super.onCleared();
        executor.shutdown(); // Clean up threads when ViewModel is destroyed
    }
}
