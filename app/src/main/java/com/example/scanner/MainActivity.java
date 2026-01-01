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
import com.example.scanner.data.ScannerDatabase;
import com.example.scanner.viewmodel.MainViewModel;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.text.SimpleDateFormat;
import java.util.concurrent.Executors;

/**
 * The main activity of the application.
 * It displays a list of scanned documents and provides entry points for capturing or importing new documents.
 * This activity uses a {@link MainViewModel} to observe document changes in the database.
 */
public class MainActivity extends AppCompatActivity {
    /** View binding for the activity layout. */
    private ActivityMainBinding binding;
    /** Adapter for displaying documents in the RecyclerView. */
    private DocumentAdapter mainAdapter;
    /** Database instance for accessing document and page data. */
    private ScannerDatabase db;
    /** Local list of document models for the adapter. */
    private final List<DocumentModel> documentList = new ArrayList<>();
    /** ViewModel for managing document data. */
    private MainViewModel viewModel;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        
        // Initialize OpenCV
        if (!org.opencv.android.OpenCVLoader.initDebug()) {
            android.util.Log.e("OpenCV", "Internal OpenCV library not found.");
        } else {
            android.util.Log.d("OpenCV", "OpenCV library found inside package. Using it!");
        }
        
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        db = ScannerDatabase.getInstance(this);
        setupUI();

        // Initialize ViewModel
        viewModel = new ViewModelProvider(this).get(MainViewModel.class);

        // Handle System Bar Padding
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        // Observe the documents for automatic UI updates
        viewModel.getAllDocuments().observe(this, documents -> {
            if (documents != null) {
                updateDocumentList(documents);
            }
        });
    }

    /**
     * Updates the internal document list from database entities and refreshes the UI.
     * This method fetches the thumbnail for each document on a background thread.
     *
     * @param entities The list of document entities from the database.
     */
    private void updateDocumentList(List<com.example.scanner.model.DocumentEntity> entities) {
        documentList.clear();

        Executors.newSingleThreadExecutor().execute(() -> {
            SimpleDateFormat dateFormat = new SimpleDateFormat("dd MMM yyyy", Locale.getDefault());
            
            for (com.example.scanner.model.DocumentEntity entity : entities) {
                // Get the first page for this document to use as a thumbnail
                com.example.scanner.model.PageEntity firstPage = db.pageDao().getFirstPageForDocument(entity.getId());
                String thumbUri = (firstPage != null) ? firstPage.getImageUri() : null;

                documentList.add(new DocumentModel(
                        (int)entity.getId(),
                        entity.getName(),
                        dateFormat.format(new Date(entity.getCreatedAt())),
                        thumbUri,
                        ""
                ));
            }

            // Refresh the list on the UI thread
            runOnUiThread(() -> {
                mainAdapter.notifyDataSetChanged();
                binding.topAppBar.setTitle("MyDocs (" + documentList.size() + ")");
            });
        });
    }

    /**
     * Initializes the user interface, sets up click listeners and the document RecyclerView.
     */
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

    /** Launcher for the gallery selection intent. */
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

    /**
     * Opens the system gallery to pick an image for scanning.
     */
    private void openGallery() {
        Intent intent = new Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI);
        intent.setType("image/*");
        galleryLauncher.launch(intent);
    }
}
