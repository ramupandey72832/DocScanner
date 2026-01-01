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

public class ScannerRepository {
    private final ScannerDatabase db;
    private final Context context;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    public ScannerRepository(Context context) {
        this.context = context.getApplicationContext();
        // FIX: Use the Singleton instance, not 'new ScannerDatabase'
        this.db = ScannerDatabase.getInstance(context);
    }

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

    public void deleteDoc(long docId) {
        executor.execute(() -> {
            // Logic to delete document and its pages
            DocumentEntity entity = new DocumentEntity("", 0);
            entity.setId(docId);
            db.documentDao().delete(entity);
        });
    }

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

    public interface OnPagesLoadedListener { void onLoaded(List<Uri> uris); }
    public interface RepositoryCallback<T> { void onComplete(T result); }
}