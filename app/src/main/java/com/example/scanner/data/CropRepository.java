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

public class CropRepository {
    private final Context context;

    public CropRepository(Context context) {
        this.context = context.getApplicationContext();
    }

    /**
     * Performs the perspective transform (crop) using OpenCV.
     * This replaces the need for the missing ImageUtils class.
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

        // Define output size (A4 aspect ratio)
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
     * Saves the bitmap to a temporary cache file.
     * This DOES NOT save to the database, preventing the "Saving Twice" bug.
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