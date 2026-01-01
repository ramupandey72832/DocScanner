package com.example.scanner;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.provider.MediaStore;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.example.scanner.databinding.ActivityMainBinding;
import com.example.scanner.model.DocumentModel;
import com.example.scanner.utils.DocumentActionsHelper;
import com.example.scanner.data.ScannerDatabase; // Updated path
import com.example.scanner.viewmodel.MainViewModel;

import java.util.ArrayList;
import java.util.List;

public class MainActivity extends AppCompatActivity {
    private ActivityMainBinding binding;
    private DocumentAdapter mainAdapter;
    private ScannerDatabase db;
    private final List<DocumentModel> documentList = new ArrayList<>();
    private MainViewModel viewModel;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        // ADD THIS LINE TO PREVENT CRASH
        if (!org.opencv.android.OpenCVLoader.initDebug()) {
            android.util.Log.e("OpenCV", "Internal OpenCV library not found.");
        } else {
            android.util.Log.d("OpenCV", "OpenCV library found inside package. Using it!");
        }
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        db = ScannerDatabase.getInstance(this);
        setupUI();

        // 1. Initialize ViewModel
        viewModel = new ViewModelProvider(this).get(MainViewModel.class);

        // 2. Handle System Bar Padding
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        // 3. Observe the documents. This replaces the need for refreshDocuments() and onResume logic.
        viewModel.getAllDocuments().observe(this, documents -> {
            if (documents != null) {
                updateDocumentList(documents);
            }
        });
    }

    private void updateDocumentList(List<com.example.scanner.model.DocumentEntity> entities) {
        documentList.clear();

        // Use standard Java Executors (Fixes the "Cannot resolve symbol firebase" error)
        java.util.concurrent.Executors.newSingleThreadExecutor().execute(() -> {
            for (com.example.scanner.model.DocumentEntity entity : entities) {
                // Get the first page for this document from the PageDao
                com.example.scanner.model.PageEntity firstPage = db.pageDao().getFirstPageForDocument(entity.getId());

                String thumbUri = (firstPage != null) ? firstPage.getImageUri() : null;

                documentList.add(new DocumentModel(
                        (int)entity.getId(),
                        entity.getName(),
                        new java.text.SimpleDateFormat("dd MMM yyyy", java.util.Locale.getDefault())
                                .format(new java.util.Date(entity.getCreatedAt())),
                        thumbUri, // Now we have the actual image URI
                        ""
                ));
            }

            // Switch back to UI thread to refresh the list
            runOnUiThread(() -> {
                mainAdapter.notifyDataSetChanged();
                binding.topAppBar.setTitle("MyDocs (" + documentList.size() + ")");
            });
        });
    }

    private void setupUI() {
        binding.btnPhoto.setOnClickListener(v -> openGallery());
        binding.btnCamera.setOnClickListener(v ->
                Toast.makeText(this, "Camera coming soon", Toast.LENGTH_SHORT).show());

        binding.recyclerViewDocuments.setLayoutManager(new LinearLayoutManager(this));

        mainAdapter = new DocumentAdapter(documentList, new DocumentAdapter.OnDocumentActionListener() {
            @Override
            public void onDocumentClick(DocumentModel doc) {
                Intent intent = new Intent(MainActivity.this, DocumentDetailActivity.class);
                intent.putExtra("DOCUMENT_ID", doc.id);
                intent.putExtra("DOCUMENT_NAME", doc.name);
                startActivity(intent);
            }

            @Override
            public void onMenuAction(DocumentModel doc, int menuItemId) {
                // Since we use LiveData, we don't need a refreshListener anymore.
                // Room will detect the change (delete/rename) and update the UI automatically.
                if (menuItemId == R.id.menu_rename) {
                    DocumentActionsHelper.showRenameDialog(MainActivity.this, doc, db, null);
                } else if (menuItemId == R.id.menu_delete) {
                    DocumentActionsHelper.showDeleteDialog(MainActivity.this, doc, db, null);
                } else if (menuItemId == R.id.menu_share) {
                    DocumentActionsHelper.shareDocument(MainActivity.this, doc, db);
                } else if (menuItemId == R.id.menu_save) {
                    DocumentActionsHelper.saveToStorage(MainActivity.this, doc, db);
                }
            }
        });
        binding.recyclerViewDocuments.setAdapter(mainAdapter);
    }

    private final ActivityResultLauncher<Intent> galleryLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> {
                if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                    Uri selectedImageUri = result.getData().getData();
                    Intent intent = new Intent(MainActivity.this, CropActivity.class);
                    intent.putExtra("imageUri", selectedImageUri.toString());
                    intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                    startActivity(intent);
                }
            }
    );

    private void openGallery() {
        Intent intent = new Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI);
        intent.setType("image/*");
        galleryLauncher.launch(intent);
    }
}