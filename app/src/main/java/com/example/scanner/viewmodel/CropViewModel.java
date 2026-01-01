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

public class CropViewModel extends AndroidViewModel {
    private final CropRepository repository;
    // FIX: Define the executor to handle background processing
    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    private final MutableLiveData<Bitmap> _originalBitmap = new MutableLiveData<>();
    public LiveData<Bitmap> originalBitmap = _originalBitmap;

    private final MutableLiveData<Uri> _cropResultUri = new MutableLiveData<>();
    public LiveData<Uri> cropResultUri = _cropResultUri;

    private final MutableLiveData<List<PointF>> _cropPoints = new MutableLiveData<>();
    public LiveData<List<PointF>> getCropPoints() { return _cropPoints; }

    public void updatePoints(List<PointF> points) {
        _cropPoints.setValue(points);
    }

    public CropViewModel(Application application) {
        super(application);
        repository = new CropRepository(application);
    }

    public void setBitmap(Bitmap bitmap) {
        _originalBitmap.setValue(bitmap);
    }

    /**
     * Processes the crop and saves the result to a temporary file.
     * Database saving is REMOVED from here to prevent duplicate entries.
     */
    // Inside CropViewModel.java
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