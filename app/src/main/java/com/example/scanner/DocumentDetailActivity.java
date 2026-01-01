package com.example.scanner;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.GridLayoutManager;
import com.example.scanner.databinding.ActivityDocumentDetailBinding;
import com.example.scanner.utils.DocumentActionsHelper;
import com.example.scanner.viewmodel.DocumentViewModel;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * Activity for displaying and managing the details of a specific document.
 * This includes viewing pages, adding new pages via camera or PDF import,
 * and exporting the document as a PDF.
 */
public class DocumentDetailActivity extends AppCompatActivity {
    private ActivityDocumentDetailBinding binding;
    private DocumentViewModel viewModel;
    private PageAdapter adapter;
    private int docId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityDocumentDetailBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        viewModel = new ViewModelProvider(this).get(DocumentViewModel.class);

        // Retrieve document ID and name from intent
        docId = getIntent().getIntExtra("DOCUMENT_ID", -1);
        String docName = getIntent().getStringExtra("DOCUMENT_NAME");

        setupUI(docName);
        observeViewModel();

        if (savedInstanceState == null) {
            if (docId != -1) {
                // Load existing document pages
                viewModel.loadPages(docId);
            } else {
                // Handle new document with initially captured pages
                ArrayList<Uri> receivedPages = getIntent().getParcelableArrayListExtra("pages");
                if (receivedPages != null) viewModel.addPages(receivedPages);
            }
        }
    }

    /**
     * Initializes the user interface components.
     * @param docName The name of the document to display in the app bar.
     */
    private void setupUI(String docName) {
        setSupportActionBar(binding.topAppBar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle(docName != null ? docName : "New Document");
        }

        binding.rvPages.setLayoutManager(new GridLayoutManager(this, 2));
        binding.topAppBar.setNavigationOnClickListener(v -> navigateToMain());

        binding.btnCamera.setOnClickListener(v -> { /* Camera Logic */ });
    }

    /**
     * Sets up observers for ViewModel LiveData.
     * Monitors the list of pages and PDF export results.
     */
    private void observeViewModel() {
        viewModel.pageList.observe(this, uris -> {
            if (adapter == null) {
                // Initialize adapter with page click listener
                adapter = new PageAdapter(uris, (uri, position) -> {
                    Intent intent = new Intent(this, PageViewerActivity.class);
                    intent.putExtra("imageUri", uri);
                    intent.putExtra("position", position);
                    intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                    startActivity(intent);
                });
                binding.rvPages.setAdapter(adapter);
            } else {
                adapter.updateList(uris);
            }
        });

        viewModel.pdfExportResult.observe(this, uri -> {
            if (uri != null) {
                // Convert file URI to content URI for safe sharing
                java.io.File file = new java.io.File(uri.getPath());

                try {
                    Uri contentUri = androidx.core.content.FileProvider.getUriForFile(
                            this,
                            getPackageName() + ".provider",
                            file
                    );

                    Intent intent = new Intent(Intent.ACTION_VIEW);
                    intent.setDataAndType(contentUri, "application/pdf");
                    intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                    intent.addFlags(Intent.FLAG_ACTIVITY_NO_HISTORY);

                    startActivity(intent);

                } catch (IllegalArgumentException e) {
                    android.util.Log.e("PDF_ERROR", "The selected file can't be shared: " + file.getName());
                    Toast.makeText(this, "Error sharing PDF", Toast.LENGTH_SHORT).show();
                }
            } else {
                Toast.makeText(this, "Failed to generate PDF", Toast.LENGTH_SHORT).show();
            }
        });
    }

    /** Flag to prevent multiple simultaneous save operations. */
    private boolean isSaving = false;

    /**
     * Automatically saves the document state to the database.
     */
    private void autoSave() {
        if (isSaving) return;
        isSaving = true;

        String name = getSupportActionBar().getTitle().toString();
        String date = new SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(new Date());

        viewModel.saveDocument(docId, name, date, () -> {
            isSaving = false;
            runOnUiThread(() -> Toast.makeText(this, "Saved", Toast.LENGTH_SHORT).show());
        });
    }

    @Override
    public boolean onCreateOptionsMenu(android.view.Menu menu) {
        getMenuInflater().inflate(R.menu.doc_top_menu, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull android.view.MenuItem item) {
        int id = item.getItemId();

        if (id == R.id.menu_import_pdf) {
            // Start PDF import process
            startActivityForResult(DocumentActionsHelper.getImportPdfIntent(), 101);
            return true;
        } else if (id == R.id.menu_blank_page) {
            // Add a blank white page
            Uri blankUri = DocumentActionsHelper.createBlankPage(this);
            if (blankUri != null) viewModel.addPages(Collections.singletonList(blankUri));
            return true;
        } else if (id == R.id.action_pdf) {
            // Trigger PDF generation and export
            String docName = binding.topAppBar.getTitle().toString();
            Toast.makeText(this, "Generating PDF...", Toast.LENGTH_SHORT).show();
            viewModel.exportToPdf(this, docName);
            return true;
        }

        return super.onOptionsItemSelected(item);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (resultCode == RESULT_OK && data != null) {
            if (requestCode == 101) {
                // Process imported PDF pages
                List<Uri> imported = DocumentActionsHelper.convertPdfToImages(this, data.getData());
                if (imported != null && !imported.isEmpty()) {
                    viewModel.addPages(imported);
                    autoSave();
                }
            }
        }
    }

    /**
     * Navigates back to the main activity and finishes the current activity.
     */
    private void navigateToMain() {
        startActivity(new Intent(this, MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP));
        finish();
    }
}
