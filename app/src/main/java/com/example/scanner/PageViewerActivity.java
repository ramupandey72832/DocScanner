package com.example.scanner;

import android.net.Uri;
import android.os.Bundle;
import androidx.appcompat.app.AppCompatActivity;
import com.example.scanner.databinding.ActivityPageViewerBinding;

public class PageViewerActivity extends AppCompatActivity {
    private ActivityPageViewerBinding binding;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityPageViewerBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        // Replace your current Uri retrieval with this:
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

        binding.topAppBar.setTitle("Page " + (position + 1));
        binding.topAppBar.setNavigationOnClickListener(v -> finish());

        // Add your new editing logic here (e.g., delete, rotate, etc.)
    }
}