package com.example.scanner.data;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.net.Uri;
import android.provider.MediaStore;

import com.example.scanner.model.DocumentEntity;
import com.example.scanner.model.PageEntity;

import java.io.File;
import java.io.FileOutputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Main repository class that coordinates data operations between the UI and the database.
 * It handles loading, saving, and deleting documents and pages, as well as PDF generation.
 * Most operations are performed asynchronously using a single-thread executor.
 */
public class ScannerRepository {
    private final ScannerDatabase db;
    private final Context context;
    /** Executor service for background tasks like database I/O and PDF generation. */
    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    /**
     * Initializes the repository with the application context and gets the database instance.
     * @param context The application context.
     */
    public ScannerRepository(Context context) {
        this.context = context.getApplicationContext();
        // FIX: Use the Singleton instance, not 'new ScannerDatabase'
        this.db = ScannerDatabase.getInstance(context);
    }

    /**
     * Asynchronously loads the image URIs for all pages belonging to a specific document.
     * @param docId    The ID of the document to load pages for.
     * @param listener Callback to receive the list of URIs.
     */
    public void loadDocumentPages(long docId, OnPagesLoadedListener listener) {
        executor.execute(() -> {
            // FIX: Use the PageDao to get entities
            List<PageEntity> pages = db.pageDao().getPagesForDocument(docId);
            List<Uri> uris = new ArrayList<>();
            for (PageEntity page : pages) {
                if (page.getImageUri() != null) {
                    uris.add(Uri.parse(page.getImageUri()));
                }
            }
            listener.onLoaded(uris);
        });
    }

    /**
     * Asynchronously deletes a document from the database.
     * @param docId The ID of the document to delete.
     */
    public void deleteDoc(long docId) {
        executor.execute(() -> {
            // Logic to delete document and its pages
            DocumentEntity entity = new DocumentEntity("", 0);
            entity.setId(docId);
            db.documentDao().delete(entity);
        });
    }

    /**
     * Saves a new document or updates an existing one, including its associated pages.
     * If updating, old pages are removed before inserting new ones to maintain consistency.
     *
     * @param docId      The document ID (0 for new, >0 for update).
     * @param name       The name of the document.
     * @param date       The creation date or timestamp.
     * @param pageUris   List of image URIs for the pages.
     * @param onComplete Callback to run after the operation finishes.
     */
    public void saveOrUpdateDocument(int docId, String name, String date, List<Uri> pageUris, Runnable onComplete) {
        executor.execute(() -> {
            long finalDocId;

            if (docId == 0) {
                // Scenario 1: Create New Document
                DocumentEntity newDoc = new DocumentEntity(name, System.currentTimeMillis());
                finalDocId = db.documentDao().insert(newDoc);
            } else {
                // Scenario 2: Update Existing Document
                finalDocId = docId;
                long timestamp;
                try {
                    timestamp = Long.parseLong(date);
                } catch (NumberFormatException e) {
                    timestamp = System.currentTimeMillis();
                }

                db.documentDao().updateNameAndDate(docId, name, timestamp);

                // FIX: Clear old pages so we don't have duplicates after editing
                db.pageDao().deletePagesForDocument(docId);
            }

            // Save the pages associated with this document
            if (pageUris != null) {
                for (int i = 0; i < pageUris.size(); i++) {
                    // Use the constructor we fixed earlier
                    PageEntity page = new PageEntity(finalDocId, pageUris.get(i).toString(), i);
                    db.pageDao().insert(page);
                }
            }

            if (onComplete != null) {
                onComplete.run();
            }
        });
    }

    /**
     * Generates a PDF document from a list of image URIs and saves it to the public Documents directory.
     * Images are scaled to fit A4 dimensions while maintaining aspect ratio.
     *
     * @param context   The context used for content resolution.
     * @param imageUris List of URIs of the images to include in the PDF.
     * @param fileName  The name of the PDF file (without extension).
     * @param callback  Callback to receive the URI of the generated PDF.
     */
    public void generatePdf(Context context, List<Uri> imageUris, String fileName, RepositoryCallback<Uri> callback) {
        executor.execute(() -> {
            android.graphics.pdf.PdfDocument document = new android.graphics.pdf.PdfDocument();
            try {
                for (int i = 0; i < imageUris.size(); i++) {
                    Bitmap bitmap = MediaStore.Images.Media.getBitmap(context.getContentResolver(), imageUris.get(i));

                    int a4Width = 2480;
                    int a4Height = 3508;

                    android.graphics.pdf.PdfDocument.PageInfo pageInfo =
                            new android.graphics.pdf.PdfDocument.PageInfo.Builder(a4Width, a4Height, i + 1).create();

                    android.graphics.pdf.PdfDocument.Page page = document.startPage(pageInfo);
                    Canvas canvas = page.getCanvas();
                    canvas.drawColor(android.graphics.Color.WHITE);

                    float scale = Math.min((float) a4Width / bitmap.getWidth(), (float) a4Height / bitmap.getHeight());
                    float left = (a4Width - bitmap.getWidth() * scale) / 2;
                    float top = (a4Height - bitmap.getHeight() * scale) / 2;

                    android.graphics.Matrix matrix = new android.graphics.Matrix();
                    matrix.postScale(scale, scale);
                    matrix.postTranslate(left, top);

                    canvas.drawBitmap(bitmap, matrix, new android.graphics.Paint(android.graphics.Paint.FILTER_BITMAP_FLAG));

                    document.finishPage(page);
                    bitmap.recycle();
                }

                File publicDocs = android.os.Environment.getExternalStoragePublicDirectory(android.os.Environment.DIRECTORY_DOCUMENTS);
                File appFolder = new File(publicDocs, "ScannerApp");
                if (!appFolder.exists()) appFolder.mkdirs();

                File file = new File(appFolder, fileName + ".pdf");
                document.writeTo(new FileOutputStream(file));

                android.media.MediaScannerConnection.scanFile(context,
                        new String[]{file.getAbsolutePath()},
                        new String[]{"application/pdf"},
                        null);

                callback.onComplete(Uri.fromFile(file));

            } catch (Exception e) {
                e.printStackTrace();
                callback.onComplete(null);
            } finally {
                document.close();
            }
        });
    }

    /** Interface for receiving loaded page URIs. */
    public interface OnPagesLoadedListener {
        /**
         * Called when pages have been loaded from the database.
         * @param uris List of image URIs.
         */
        void onLoaded(List<Uri> uris);
    }

    /** Generic callback for repository operations. */
    public interface RepositoryCallback<T> {
        /**
         * Called when the operation is complete.
         * @param result The result of the operation.
         */
        void onComplete(T result);
    }
}
