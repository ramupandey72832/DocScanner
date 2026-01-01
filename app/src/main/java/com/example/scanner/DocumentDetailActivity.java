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

        docId = getIntent().getIntExtra("DOCUMENT_ID", -1);
        String docName = getIntent().getStringExtra("DOCUMENT_NAME");

        setupUI(docName);
        observeViewModel();

        if (savedInstanceState == null) {
            if (docId != -1) {
                viewModel.loadPages(docId);
            } else {
                ArrayList<Uri> receivedPages = getIntent().getParcelableArrayListExtra("pages");
                if (receivedPages != null) viewModel.addPages(receivedPages);
            }
        }
    }

    private void setupUI(String docName) {
        setSupportActionBar(binding.topAppBar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle(docName != null ? docName : "New Document");
        }

        binding.rvPages.setLayoutManager(new GridLayoutManager(this, 2));
        binding.topAppBar.setNavigationOnClickListener(v -> navigateToMain());

        binding.btnCamera.setOnClickListener(v -> { /* Camera Logic */ });
    }

    private void observeViewModel() {
        viewModel.pageList.observe(this, uris -> {
            if (adapter == null) {
                // Pass the listener here
                adapter = new PageAdapter(uris, (uri, position) -> {
                    Intent intent = new Intent(this, PageViewerActivity.class);

                    intent.putExtra("imageUri", uri);
                    intent.putExtra("position", position);
                    // ADD THIS LINE:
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
                // 1. Convert the file URI to a safe Content URI using FileProvider
                // The 'uri' coming from ViewModel is a file:// URI
                java.io.File file = new java.io.File(uri.getPath());

                try {
                    Uri contentUri = androidx.core.content.FileProvider.getUriForFile(
                            this,
                            getPackageName() + ".provider",
                            file
                    );

                    // 2. Create the Intent to view the PDF
                    Intent intent = new Intent(Intent.ACTION_VIEW);
                    intent.setDataAndType(contentUri, "application/pdf");

                    // 3. Grant temporary read permission (Crucial for Android 7.0+)
                    intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                    intent.addFlags(Intent.FLAG_ACTIVITY_NO_HISTORY);

                    // 4. Start the PDF Viewer app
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

    private boolean isSaving = false;

    private void autoSave() {
        if (isSaving) return; // Prevent concurrent saves
        isSaving = true;

        String name = getSupportActionBar().getTitle().toString();
        String date = new SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(new Date());

        viewModel.saveDocument(docId, name, date, () -> {
            isSaving = false; // Reset flag when done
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
            startActivityForResult(DocumentActionsHelper.getImportPdfIntent(), 101);
            return true;
        } else if (id == R.id.menu_blank_page) {
            Uri blankUri = DocumentActionsHelper.createBlankPage(this);
            if (blankUri != null) viewModel.addPages(Collections.singletonList(blankUri));
            return true;
        } else if (id == R.id.action_pdf) { // <--- Add this block here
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
                List<Uri> imported = DocumentActionsHelper.convertPdfToImages(this, data.getData());
                if (imported != null && !imported.isEmpty()) {
                    viewModel.addPages(imported);
                    // Trigger save ONCE after the import is processed
                    autoSave();
                }
            }
        }
    }

    private void navigateToMain() {
        startActivity(new Intent(this, MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP));
        finish();
    }
}