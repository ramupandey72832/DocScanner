package com.example.scanner;

import android.net.Uri;
import android.os.Bundle;
import androidx.appcompat.app.AppCompatActivity;
import com.example.scanner.databinding.ActivityPageViewerBinding;

/**
 * Activity for viewing a document page in full-screen mode.
 * It provides a detailed view of the scanned image and navigation back to the document details.
 */
public class PageViewerActivity extends AppCompatActivity {
    /** View binding for the activity layout. */
    private ActivityPageViewerBinding binding;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityPageViewerBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        // Retrieve the image URI and its position from the starting Intent.
        Uri imageUri;
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
            imageUri = getIntent().getParcelableExtra("imageUri", Uri.class);
        } else {
            imageUri = getIntent().getParcelableExtra("imageUri");
        }
        int position = getIntent().getIntExtra("position", 0);

        if (imageUri != null) {
            binding.ivFullScreen.setImageURI(imageUri);
        }

        // Set the title based on the page number and handle back navigation.
        binding.topAppBar.setTitle("Page " + (position + 1));
        binding.topAppBar.setNavigationOnClickListener(v -> finish());

        // Future extension: Add editing logic here (e.g., delete, rotate, etc.)
    }
}
