package com.example.scanner.data;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.PointF;
import android.net.Uri;

import com.example.scanner.model.DocumentEntity;
import com.example.scanner.model.PageEntity;

import org.opencv.android.Utils;
import org.opencv.core.Mat;
import org.opencv.core.MatOfPoint2f;
import org.opencv.core.Point;
import org.opencv.imgproc.Imgproc;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Repository class responsible for handling image cropping and perspective transformation operations.
 * It leverages OpenCV to transform a quadrilateral selection into a rectified rectangular view.
 */
public class CropRepository {
    private final Context context;

    /**
     * Initializes the CropRepository with the application context.
     *
     * @param context The application context.
     */
    public CropRepository(Context context) {
        this.context = context.getApplicationContext();
    }

    /**
     * Performs a perspective transform (crop) on the provided bitmap based on the selected points.
     * This method scales the input points from the view coordinate system to the bitmap's resolution,
     * calculates the perspective transform matrix, and warps the image into a standardized A4 aspect ratio.
     *
     * @param bitmap     The source bitmap to crop.
     * @param points     A list of 4 {@link PointF} objects representing the corners of the crop area.
     * @param viewWidth  The width of the view where the points were defined (used for scaling).
     * @param viewHeight The height of the view where the points were defined (used for scaling).
     * @return A new {@link Bitmap} containing the cropped and rectified document.
     */
    public Bitmap cropImage(Bitmap bitmap, List<PointF> points, int viewWidth, int viewHeight) {
        float scaleX = (float) bitmap.getWidth() / viewWidth;
        float scaleY = (float) bitmap.getHeight() / viewHeight;

        Point[] srcPoints = new Point[4];
        for (int i = 0; i < 4; i++) {
            srcPoints[i] = new Point(points.get(i).x * scaleX, points.get(i).y * scaleY);
        }

        Mat srcMat = new Mat();
        Utils.bitmapToMat(bitmap, srcMat);

        // Define output size (A4 aspect ratio: ~1:1.41)
        double resultWidth = 1080;
        double resultHeight = 1500;
        Point[] dstPoints = {
                new Point(0, 0), new Point(resultWidth, 0),
                new Point(resultWidth, resultHeight), new Point(0, resultHeight)
        };

        Mat perspectiveTransform = Imgproc.getPerspectiveTransform(
                new MatOfPoint2f(srcPoints), new MatOfPoint2f(dstPoints)
        );

        Mat dstMat = new Mat();
        Imgproc.warpPerspective(srcMat, dstMat, perspectiveTransform,
                new org.opencv.core.Size(resultWidth, resultHeight));

        Bitmap resultBitmap = Bitmap.createBitmap((int)resultWidth, (int)resultHeight, Bitmap.Config.ARGB_8888);
        Utils.matToBitmap(dstMat, resultBitmap);

        // Cleanup OpenCV memory
        srcMat.release();
        dstMat.release();
        perspectiveTransform.release();

        return resultBitmap;
    }

    /**
     * Saves a bitmap to the application's cache directory for temporary storage.
     * This is useful for passing images between activities or fragments before final persistence.
     *
     * @param bitmap The bitmap to save.
     * @return The {@link Uri} of the saved temporary file, or {@code null} if saving failed.
     */
    public Uri saveToCache(Bitmap bitmap) {
        File cacheDir = context.getCacheDir();
        File tempFile = new File(cacheDir, "temp_crop_" + System.currentTimeMillis() + ".jpg");

        try (FileOutputStream out = new FileOutputStream(tempFile)) {
            bitmap.compress(Bitmap.CompressFormat.JPEG, 100, out);
            return Uri.fromFile(tempFile);
        } catch (IOException e) {
            e.printStackTrace();
            return null;
        }
    }
}
