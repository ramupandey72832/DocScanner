package com.example.scanner;

import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.net.Uri;
import android.os.Bundle;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;
import com.example.scanner.databinding.ActivityEditImageBinding;
import com.example.scanner.utils.DocumentActionsHelper;
import com.example.scanner.viewmodel.EditImageViewModel;
import org.opencv.android.OpenCVLoader;

/**
 * Activity for editing scanned images.
 * Provides features like applying filters (OpenCV), toggling black and white mode,
 * rotating the image, and saving the final result to the document.
 */
public class EditImageActivity extends AppCompatActivity {
    private ActivityEditImageBinding binding;
    private EditImageViewModel viewModel;
    /** The original bitmap received from the previous activity. */
    private Bitmap originalBitmap;
    /** Guard flag to prevent multiple simultaneous save operations. */
    private boolean isSaving = false;
    /** The ID of the document being edited, or 0 if it's a new document. */
    private long docId = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityEditImageBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        // Initialize OpenCV for image processing
        if (!OpenCVLoader.initDebug()) {
            Toast.makeText(this, "OpenCV Error", Toast.LENGTH_SHORT).show();
        }

        docId = getIntent().getLongExtra("documentId", 0);
        viewModel = new ViewModelProvider(this).get(EditImageViewModel.class);

        setupObservers();
        loadImage();
        setupListeners();
    }

    /**
     * Sets up observers for ViewModel LiveData.
     * Monitors changes to the processed bitmap, filter states, and saving status.
     */
    private void setupObservers() {
        // Observe the bitmap changes from the ViewModel
        viewModel.currentBitmap.observe(this, bitmap -> {
            if (bitmap != null) {
                binding.imagePreview.setImageBitmap(bitmap);
            }
        });

        // Observe Black and White filter toggle
        viewModel.isBlackAndWhite.observe(this, isBw -> {
            if (isBw) applyBwFilter(); else binding.imagePreview.clearColorFilter();
            updateToggleUI(isBw);
        });

        // Observe the save result to navigate back to the main screen
        viewModel.saveResult.observe(this, uri -> {
            if (uri != null) {
                Toast.makeText(this, "Document Saved!", Toast.LENGTH_SHORT).show();

                // Navigate back to MainActivity and clear the task stack
                Intent intent = new Intent(this, MainActivity.class);
                intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
                startActivity(intent);
                finish();
            }
        });
    }

    /**
     * Initializes click listeners for UI components including filters, rotation, and save actions.
     */
    private void setupListeners() {
        // Filter Listeners
        binding.layoutFilterOriginal.setOnClickListener(v -> viewModel.setInitialBitmap(originalBitmap));
        binding.layoutFilterPhoto.setOnClickListener(v -> viewModel.applyFilter(originalBitmap, "photo"));
        binding.layoutFilterDocs.setOnClickListener(v -> viewModel.applyFilter(originalBitmap, "docs"));
        binding.layoutFilterClear.setOnClickListener(v -> viewModel.applyFilter(originalBitmap, "clear"));

        // B&W Toggle
        binding.layoutToggleBw.setOnClickListener(v -> viewModel.toggleBlackAndWhite());

        // Rotation Listener
        binding.btnRotate.setOnClickListener(v ->
                binding.imagePreview.setRotation(binding.imagePreview.getRotation() + 90f));

        // SAVE BUTTON - Handles final bitmap processing and persistence
        binding.btnSaveInDocument.setOnClickListener(v -> {
            if (isSaving) return; // Guard clause

            isSaving = true;
            binding.btnSaveInDocument.setEnabled(false); // Disable UI immediately

            try {
                // 1. Capture the current state of the image (including rotations/filters)
                Bitmap result = Bitmap.createBitmap(binding.imagePreview.getWidth(),
                        binding.imagePreview.getHeight(), Bitmap.Config.ARGB_8888);
                Canvas canvas = new Canvas(result);
                binding.imagePreview.draw(canvas);

                // 2. Remove transparency (Fixes the "Black Page" issue in PDFs)
                Bitmap finalBitmap = DocumentActionsHelper.removeTransparency(result);

                // 3. Save to Database via ViewModel
                viewModel.saveImage(finalBitmap, docId);

                // 4. Cleanup temporary bitmap
                if (result != null && !result.isRecycled()) {
                    result.recycle();
                }
            } catch (Exception e) {
                isSaving = false;
                binding.btnSaveInDocument.setEnabled(true);
                Toast.makeText(this, "Save failed: " + e.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }

    /**
     * Loads the image URI from the intent and initializes the bitmap in the ViewModel.
     */
    private void loadImage() {
        String uriStr = getIntent().getStringExtra("imageUri");
        if (uriStr != null) {
            try {
                Uri imageUri = Uri.parse(uriStr);
                originalBitmap = android.provider.MediaStore.Images.Media.getBitmap(getContentResolver(), imageUri);
                viewModel.setInitialBitmap(originalBitmap);
            } catch (Exception e) {
                Toast.makeText(this, "Load Failed", Toast.LENGTH_SHORT).show();
                finish();
            }
        }
    }

    /**
     * Applies a simple grayscale color filter to the image preview.
     */
    private void applyBwFilter() {
        android.graphics.ColorMatrix matrix = new android.graphics.ColorMatrix();
        matrix.setSaturation(0);
        binding.imagePreview.setColorFilter(new android.graphics.ColorMatrixColorFilter(matrix));
    }

    /**
     * Updates the UI state of the Black and White toggle button.
     * @param isBw True if the filter is active, false otherwise.
     */
    private void updateToggleUI(boolean isBw) {
        binding.tvBwStatus.setText(isBw ? "B&W: On" : "B&W: Off");
        binding.imgBwStatus.setColorFilter(isBw ? android.graphics.Color.YELLOW : android.graphics.Color.WHITE);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        // Clean up memory when activity is destroyed
        if (originalBitmap != null && !originalBitmap.isRecycled()) {
            originalBitmap.recycle();
        }
        binding = null;
    }
}
