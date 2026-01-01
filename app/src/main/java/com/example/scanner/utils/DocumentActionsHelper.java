package com.example.scanner.utils;

import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.pdf.PdfDocument;
import android.graphics.pdf.PdfRenderer;
import android.net.Uri;
import android.os.Environment;
import android.os.ParcelFileDescriptor;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.core.content.FileProvider;

import com.example.scanner.data.ScannerDatabase;
import com.example.scanner.model.DocumentModel;
import com.example.scanner.model.DocumentEntity;
import com.example.scanner.model.PageEntity;

import java.io.File;
import java.io.FileOutputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Executors;

/**
 * Utility class providing helper methods for document-related actions such as
 * importing PDFs, sharing, saving to storage, and performing CRUD operations via UI dialogs.
 */
public class DocumentActionsHelper {

    /**
     * Callback interface to notify when a document action (like rename or delete) is complete.
     */
    public interface OnActionCompleteListener {
        /**
         * Called when the action has successfully finished.
         */
        void onComplete();
    }

    /**
     * Creates an intent to pick a PDF file from the device's storage.
     *
     * @return An intent configured for PDF file selection.
     */
    public static Intent getImportPdfIntent() {
        Intent intent = new Intent(Intent.ACTION_GET_CONTENT);
        intent.setType("application/pdf");
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        return intent;
    }

    /**
     * Converts each page of a PDF file into a separate image and returns their URIs.
     * The images are saved temporarily in the application's cache directory.
     *
     * @param context The context used for content resolution and cache access.
     * @param pdfUri  The URI of the source PDF file.
     * @return A list of {@link Uri} objects for the generated images, or an empty list if conversion fails.
     */
    public static List<Uri> convertPdfToImages(Context context, Uri pdfUri) {
        List<Uri> imageUris = new ArrayList<>();
        try {
            ParcelFileDescriptor fd = context.getContentResolver().openFileDescriptor(pdfUri, "r");
            if (fd == null) return null;

            PdfRenderer renderer = new PdfRenderer(fd);
            for (int i = 0; i < renderer.getPageCount(); i++) {
                PdfRenderer.Page page = renderer.openPage(i);

                Bitmap bitmap = Bitmap.createBitmap(page.getWidth(), page.getHeight(), Bitmap.Config.ARGB_8888);
                Canvas canvas = new Canvas(bitmap);
                canvas.drawColor(Color.WHITE);
                page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY);

                // Save bitmap to file
                File imageFile = new File(context.getCacheDir(), "imported_pdf_" + System.currentTimeMillis() + "_" + i + ".jpg");
                FileOutputStream out = new FileOutputStream(imageFile);
                bitmap.compress(Bitmap.CompressFormat.JPEG, 90, out);
                out.close();

                imageUris.add(Uri.fromFile(imageFile));
                page.close();
            }
            renderer.close();
            fd.close();
        } catch (Exception e) {
            e.printStackTrace();
        }
        return imageUris;
    }

    /**
     * Creates a blank white page image and returns its URI.
     *
     * @param context The context used for cache access.
     * @return The {@link Uri} of the created blank page, or {@code null} if creation fails.
     */
    public static Uri createBlankPage(Context context) {
        try {
            Bitmap bitmap = Bitmap.createBitmap(1080, 1500, Bitmap.Config.ARGB_8888);
            Canvas canvas = new Canvas(bitmap);
            canvas.drawColor(Color.WHITE);

            File file = new File(context.getCacheDir(), "blank_" + System.currentTimeMillis() + ".jpg");
            FileOutputStream out = new FileOutputStream(file);
            bitmap.compress(Bitmap.CompressFormat.JPEG, 90, out);
            out.close();
            return Uri.fromFile(file);
        } catch (Exception e) {
            return null;
        }
    }

    /**
     * Flattens a bitmap by drawing it onto a solid white background.
     * This prevents transparent areas from appearing black when saved as JPEG or PDF.
     *
     * @param source The source bitmap which may contain transparency.
     * @return A new bitmap with a solid white background, or {@code null} if the source is null.
     */
    public static Bitmap removeTransparency(Bitmap source) {
        if (source == null) return null;

        // Create a new bitmap with the same dimensions
        Bitmap newBitmap = Bitmap.createBitmap(source.getWidth(), source.getHeight(), Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(newBitmap);

        // Fill the background with solid white
        canvas.drawColor(android.graphics.Color.WHITE);

        // Draw the original image on top of the white background
        canvas.drawBitmap(source, 0, 0, null);

        return newBitmap;
    }

    /**
     * Generates a PDF for the given document and opens the system share sheet.
     *
     * @param context The context used for starting activities and file provision.
     * @param doc     The document model to share.
     * @param db      The database instance to retrieve document pages.
     */
    public static void shareDocument(Context context, DocumentModel doc, ScannerDatabase db) {
        generatePdfFile(context, doc, db, (file) -> {
            if (file != null) {
                Uri uri = FileProvider.getUriForFile(context, context.getPackageName() + ".provider", file);
                Intent intent = new Intent(Intent.ACTION_SEND);
                intent.setType("application/pdf");
                intent.putExtra(Intent.EXTRA_STREAM, uri);
                intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                context.startActivity(Intent.createChooser(intent, "Share PDF"));
            }
        });
    }

    /**
     * Generates a PDF for the given document and saves it to the public "Documents/MyScanner" folder.
     *
     * @param context The context used for UI feedback and file I/O.
     * @param doc     The document model to save.
     * @param db      The database instance to retrieve document pages.
     */
    public static void saveToStorage(Context context, DocumentModel doc, ScannerDatabase db) {
        generatePdfFile(context, doc, db, (file) -> {
            if (file != null) {
                try {
                    File publicDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOCUMENTS);
                    File appFolder = new File(publicDir, "MyScanner");
                    if (!appFolder.exists()) appFolder.mkdirs();

                    File destFile = new File(appFolder, doc.name + ".pdf");

                    // Copy from internal cache to public storage
                    java.nio.channels.FileChannel source = new java.io.FileInputStream(file).getChannel();
                    java.nio.channels.FileChannel destination = new java.io.FileOutputStream(destFile).getChannel();
                    destination.transferFrom(source, 0, source.size());
                    source.close();
                    destination.close();

                    Toast.makeText(context, "Saved to Documents/MyScanner", Toast.LENGTH_LONG).show();
                } catch (Exception e) {
                    Toast.makeText(context, "Save failed: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                }
            }
        });
    }

    /**
     * Internal helper to create a PDF file from the pages of a document stored in the database.
     * This operation is performed on a background thread.
     *
     * @param context  The context used for content resolution.
     * @param doc      The document to generate a PDF for.
     * @param db       The database instance.
     * @param listener Callback to receive the generated PDF file.
     */
    private static void generatePdfFile(Context context, DocumentModel doc, ScannerDatabase db, OnPdfGeneratedListener listener) {
        Executors.newSingleThreadExecutor().execute(() -> {
            PdfDocument pdfDocument = new PdfDocument();
            try {
                List<PageEntity> pages = db.pageDao().getPagesForDocument(doc.id);
                if (pages.isEmpty()) return;

                for (int i = 0; i < pages.size(); i++) {
                    Uri imageUri = Uri.parse(pages.get(i).getImageUri());
                    Bitmap bitmap = BitmapFactory.decodeStream(context.getContentResolver().openInputStream(imageUri));

                    if (bitmap != null) {
                        PdfDocument.PageInfo pageInfo = new PdfDocument.PageInfo.Builder(bitmap.getWidth(), bitmap.getHeight(), i + 1).create();
                        PdfDocument.Page page = pdfDocument.startPage(pageInfo);
                        Canvas canvas = page.getCanvas();
                        canvas.drawBitmap(bitmap, 0, 0, null);
                        pdfDocument.finishPage(page);
                        bitmap.recycle();
                    }
                }

                File tempFile = new File(context.getCacheDir(), doc.name + ".pdf");
                pdfDocument.writeTo(new FileOutputStream(tempFile));
                pdfDocument.close();

                new android.os.Handler(android.os.Looper.getMainLooper()).post(() -> listener.onGenerated(tempFile));

            } catch (Exception e) {
                e.printStackTrace();
                new android.os.Handler(android.os.Looper.getMainLooper()).post(() -> listener.onGenerated(null));
            }
        });
    }

    /**
     * Internal callback for PDF generation status.
     */
    private interface OnPdfGeneratedListener {
        /**
         * Called when the PDF file has been generated.
         * @param file The generated PDF file, or {@code null} if generation failed.
         */
        void onGenerated(File file);
    }

    /**
     * Displays a dialog to rename a document.
     *
     * @param context  The context to show the dialog in.
     * @param doc      The document to rename.
     * @param db       The database instance to update the record.
     * @param listener Callback for action completion.
     */
    public static void showRenameDialog(Context context, DocumentModel doc, ScannerDatabase db, OnActionCompleteListener listener) {
        android.widget.EditText input = new android.widget.EditText(context);
        input.setText(doc.name);
        new androidx.appcompat.app.AlertDialog.Builder(context)
                .setTitle("Rename")
                .setView(input)
                .setPositiveButton("OK", (d, w) -> {
                    Executors.newSingleThreadExecutor().execute(() -> {
                        com.example.scanner.model.DocumentEntity entity = db.documentDao().getDocumentById(doc.id);
                        if (entity != null) {
                            entity.setName(input.getText().toString());
                            db.documentDao().update(entity);
                            if (listener != null) listener.onComplete();
                        }
                    });
                }).show();
    }

    /**
     * Displays a confirmation dialog to delete a document.
     *
     * @param context  The context to show the dialog in.
     * @param doc      The document to delete.
     * @param db       The database instance to delete the record.
     * @param listener Callback for action completion.
     */
    public static void showDeleteDialog(Context context, DocumentModel doc, ScannerDatabase db, OnActionCompleteListener listener) {
        new androidx.appcompat.app.AlertDialog.Builder(context)
                .setTitle("Delete")
                .setMessage("Delete this document?")
                .setPositiveButton("Delete", (d, w) -> {
                    Executors.newSingleThreadExecutor().execute(() -> {
                        com.example.scanner.model.DocumentEntity entity = db.documentDao().getDocumentById(doc.id);
                        if (entity != null) {
                            db.documentDao().delete(entity);
                            if (listener != null) listener.onComplete();
                        }
                    });
                }).show();
    }
}
