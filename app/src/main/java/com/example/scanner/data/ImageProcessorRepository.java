package com.example.scanner.data;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.net.Uri;

import com.example.scanner.model.DocumentEntity;
import com.example.scanner.model.PageEntity;

import org.opencv.android.Utils;
import org.opencv.core.Mat;
import org.opencv.imgproc.Imgproc;

import java.io.File;
import java.io.FileOutputStream;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Repository class responsible for image processing tasks, file management, and database operations
 * related to scanned documents and pages.
 *
 * This class uses OpenCV for image filtering and handles both temporary and permanent file storage.
 */
public class ImageProcessorRepository {
    /** Executor service for background operations such as image processing and file I/O. */
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final Context context;
    private final ScannerDatabase database;
    private final DocumentDao documentDao;
    private final PageDao pageDao;

    /**
     * Initializes the repository with the application context and database DAOs.
     *
     * @param context The application context.
     */
    public ImageProcessorRepository(Context context) {
        this.context = context.getApplicationContext();
        this.database = ScannerDatabase.getInstance(this.context);
        this.documentDao = database.documentDao();
        this.pageDao = database.pageDao();
    }

    /**
     * Callback interface for asynchronous image filtering results.
     */
    public interface FilterCallback {
        /**
         * Called when the filter has been applied to the bitmap.
         * @param bitmap The resulting processed bitmap.
         */
        void onFilterApplied(Bitmap bitmap);
    }

    /**
     * Callback interface for asynchronous file saving operations.
     */
    public interface SaveCallback {
        /**
         * Called when the image has been successfully saved.
         * @param uri The URI of the saved file.
         */
        void onSaved(Uri uri);
    }

    /**
     * Applies OpenCV filters to the bitmap on a background thread.
     * Supported types: "photo", "docs", "clear", or default (no change).
     *
     * @param original The original bitmap to process.
     * @param type     The type of filter to apply.
     * @param callback The callback to deliver the result on the background thread.
     */
    public void applyFilter(Bitmap original, String type, FilterCallback callback) {
        executor.execute(() -> {
            if (original == null) return;

            Mat src = new Mat();
            Utils.bitmapToMat(original, src);
            Mat dest = new Mat();

            switch (type) {
                case "photo":
                    Imgproc.GaussianBlur(src, dest, new org.opencv.core.Size(0, 0), 3);
                    org.opencv.core.Core.addWeighted(src, 1.5, dest, -0.5, 0, dest);
                    break;
                case "docs":
                    Imgproc.cvtColor(src, dest, Imgproc.COLOR_BGR2GRAY);
                    Imgproc.adaptiveThreshold(dest, dest, 255, Imgproc.ADAPTIVE_THRESH_GAUSSIAN_C,
                            Imgproc.THRESH_BINARY, 15, 10);
                    break;
                case "clear":
                    Imgproc.cvtColor(src, src, Imgproc.COLOR_RGBA2RGB);
                    Mat temp = new Mat();
                    Imgproc.bilateralFilter(src, temp, 9, 75, 75);
                    temp.convertTo(dest, -1, 1.2, 10);
                    temp.release();
                    break;
                default:
                    src.copyTo(dest);
            }

            Bitmap result = Bitmap.createBitmap(dest.cols(), dest.rows(), Bitmap.Config.ARGB_8888);
            Utils.matToBitmap(dest, result);

            // Cleanup OpenCV memory
            src.release();
            dest.release();

            callback.onFilterApplied(result);
        });
    }

    /**
     * Flattens transparency to white and saves the bitmap to a permanent file in external storage.
     * This prevents issues such as "Black Pages" in generated PDFs by ensuring a solid background.
     *
     * @param bitmap The bitmap to save.
     * @return The URI of the saved file, or null if an error occurred.
     */
    public Uri saveBitmapToFile(Bitmap bitmap) {
        if (bitmap == null) return null;

        Bitmap whiteBgBitmap = null;
        try {
            // 1. Create a white background bitmap to remove transparency
            whiteBgBitmap = Bitmap.createBitmap(bitmap.getWidth(), bitmap.getHeight(), Bitmap.Config.ARGB_8888);
            Canvas canvas = new Canvas(whiteBgBitmap);
            canvas.drawColor(Color.WHITE);
            canvas.drawBitmap(bitmap, 0, 0, null);

            // 2. Generate unique filename in external files dir
            String fileName = "scanned_" + System.currentTimeMillis() + ".jpg";
            File file = new File(context.getExternalFilesDir(null), fileName);

            // 3. Save as JPEG
            try (FileOutputStream fos = new FileOutputStream(file)) {
                whiteBgBitmap.compress(Bitmap.CompressFormat.JPEG, 90, fos);
            }

            return Uri.fromFile(file);
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        } finally {
            if (whiteBgBitmap != null && !whiteBgBitmap.isRecycled()) {
                whiteBgBitmap.recycle();
            }
        }
    }

    /**
     * Creates a new document entry in the database.
     * This makes the document visible in the main application view.
     *
     * @param name The name of the document.
     * @return The ID of the newly created document.
     */
    public long createNewDocument(String name) {
        DocumentEntity document = new DocumentEntity();
        document.setName(name);
        document.setCreatedAt(System.currentTimeMillis());
        return documentDao.insert(document);
    }

    /**
     * Inserts a page record into the database, linked to a specific document.
     *
     * @param docId The ID of the document this page belongs to.
     * @param uri   The URI of the saved image file for this page.
     */
    public void insertPage(long docId, Uri uri) {
        PageEntity page = new PageEntity(docId, uri.toString(), 0);
        pageDao.insert(page);
    }

    /**
     * Saves a bitmap to the application's cache directory for temporary use.
     * This is performed asynchronously.
     *
     * @param bitmap   The bitmap to save temporarily.
     * @param callback The callback to receive the resulting URI.
     */
    public void saveBitmapToTemp(Bitmap bitmap, SaveCallback callback) {
        executor.execute(() -> {
            try {
                File tempFile = new File(context.getCacheDir(), "temp_page_" + System.currentTimeMillis() + ".jpg");
                try (FileOutputStream out = new FileOutputStream(tempFile)) {
                    bitmap.compress(Bitmap.CompressFormat.JPEG, 85, out);
                }
                callback.onSaved(Uri.fromFile(tempFile));
            } catch (Exception e) {
                e.printStackTrace();
            }
        });
    }
}
