package com.example.scanner;

import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.PointF;
import android.net.Uri;
import android.os.Bundle;
import android.provider.MediaStore;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;

import com.example.scanner.databinding.ActivityCropBinding;
import com.example.scanner.viewmodel.CropViewModel;

import org.opencv.android.OpenCVLoader;

import java.util.ArrayList;
import java.util.List;

/**
 * Activity responsible for allowing the user to select the document area within an image.
 * It provides a crop overlay with draggable points and uses OpenCV for image processing.
 */
public class CropActivity extends AppCompatActivity {
    private ActivityCropBinding binding;
    private CropViewModel viewModel;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        
        // Initialize OpenCV
        if (!OpenCVLoader.initDebug()) {
            Toast.makeText(this, "OpenCV initialization failed", Toast.LENGTH_SHORT).show();
        }

        binding = ActivityCropBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        viewModel = new ViewModelProvider(this).get(CropViewModel.class);

        setupObservers();
        setupCropView();
        handleIntent();

        binding.btnDone.setOnClickListener(v -> {
            viewModel.processCrop(
                    binding.cropOverlay.getPoints(),
                    binding.cropOverlay.getWidth(),
                    binding.cropOverlay.getHeight()
            );
        });
    }

    /**
     * Sets up observers for ViewModel LiveData.
     * Monitors changes to the original bitmap and the crop processing result.
     */
    private void setupObservers() {
        // Observe bitmap to update UI
        viewModel.originalBitmap.observe(this, bitmap -> {
            binding.imageView.setImageBitmap(bitmap);
            binding.cropOverlay.post(this::setupDefaultPoints);
        });

        // Observe crop result to navigate to EditImageActivity
        viewModel.cropResultUri.observe(this, uri -> {
            if (uri != null) {
                Intent intent = new Intent(this, EditImageActivity.class);
                intent.putExtra("imageUri", uri.toString());
                intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                startActivity(intent);
                finish();
            }
        });
    }

    /**
     * Extracts the image URI from the intent and loads the bitmap into the ViewModel.
     */
    private void handleIntent() {
        String imageUriString = getIntent().getStringExtra("imageUri");
        if (imageUriString != null) {
            try {
                Uri imageUri = Uri.parse(imageUriString);
                Bitmap source = MediaStore.Images.Media.getBitmap(getContentResolver(), imageUri);
                viewModel.setBitmap(source.copy(Bitmap.Config.ARGB_8888, true));
            } catch (Exception e) {
                Toast.makeText(this, "Failed to load image", Toast.LENGTH_SHORT).show();
            }
        }
    }

    /**
     * Initializes the crop points to a default rectangular selection if no points are currently set.
     */
    private void setupDefaultPoints() {
        // Only set default points if the ViewModel doesn't have any yet
        if (viewModel.getCropPoints().getValue() != null) return;

        float width = binding.cropOverlay.getWidth();
        float height = binding.cropOverlay.getHeight();
        if (width == 0 || height == 0) return;

        List<PointF> initialPoints = new ArrayList<>();
        initialPoints.add(new PointF(width * 0.15f, height * 0.15f));
        initialPoints.add(new PointF(width * 0.85f, height * 0.15f));
        initialPoints.add(new PointF(width * 0.85f, height * 0.85f));
        initialPoints.add(new PointF(width * 0.15f, height * 0.85f));

        // MVVM WAY: Update the ViewModel, which then updates the View via the observer
        viewModel.updatePoints(initialPoints);
    }

    /**
     * Configures the crop overlay view by linking it to the ViewModel's crop points.
     * Ensures bidirectional synchronization between the UI and the ViewModel.
     */
    private void setupCropView() {
        // 1. Set initial points from ViewModel if they exist
        viewModel.getCropPoints().observe(this, points -> {
            binding.cropOverlay.setPoints(points);
        });

        // 2. Listen for UI changes and update ViewModel (MVVM Compliance)
        binding.cropOverlay.setOnPointsChangeListener(points -> {
            viewModel.updatePoints(points);
        });
    }
}
