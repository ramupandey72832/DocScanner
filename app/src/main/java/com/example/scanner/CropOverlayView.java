package com.example.scanner;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.PointF;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.View;
import java.util.ArrayList;
import java.util.List;

/**
 * A custom view that provides a crop overlay for selecting a document area.
 * It displays a quadrilateral with draggable corner points and notifies listeners of changes.
 */
public class CropOverlayView extends View {
    private final Paint linePaint = new Paint();
    private final Paint pointPaint = new Paint();
    private final List<PointF> points = new ArrayList<>();
    private int selectedPointIndex = -1;
    /** Threshold distance for touch detection of corner points. */
    private static final float TOUCH_THRESHOLD = 80f;

    /**
     * Interface definition for a callback to be invoked when the crop points are changed.
     */
    public interface OnPointsChangeListener {
        /**
         * Called when the positions of the crop points have been updated.
         * @param points The updated list of 4 {@link PointF} objects.
         */
        void onPointsChanged(List<PointF> points);
    }
    private OnPointsChangeListener listener;

    /**
     * Constructs a new CropOverlayView.
     * @param context The context in which the view is running.
     * @param attrs   The attributes of the XML tag that is inflating the view.
     */
    public CropOverlayView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    /**
     * Initializes the paint objects for drawing lines and points.
     */
    private void init() {
        linePaint.setColor(Color.GREEN);
        linePaint.setStrokeWidth(5f);
        linePaint.setStyle(Paint.Style.STROKE);
        linePaint.setAntiAlias(true);

        pointPaint.setColor(Color.GREEN);
        pointPaint.setStrokeWidth(30f); // Slightly larger for visibility
        pointPaint.setStrokeCap(Paint.Cap.ROUND);
        pointPaint.setAntiAlias(true);
    }

    /**
     * Sets the listener for point change events.
     * @param listener The listener to be notified.
     */
    public void setOnPointsChangeListener(OnPointsChangeListener listener) {
        this.listener = listener;
    }

    /**
     * Sets the crop points and redraws the view.
     * @param newPoints The list of 4 {@link PointF} objects representing the corners.
     */
    public void setPoints(List<PointF> newPoints) {
        if (newPoints == null || newPoints.isEmpty()) return;
        this.points.clear();
        this.points.addAll(newPoints);
        invalidate();
    }

    /**
     * Gets the current list of crop points.
     * @return A list containing the 4 {@link PointF} corner points.
     */
    public List<PointF> getPoints() { return points; }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (points.size() < 4) return;

        // Draw lines between points (Polygon)
        for (int i = 0; i < 4; i++) {
            PointF start = points.get(i);
            PointF end = points.get((i + 1) % 4);
            canvas.drawLine(start.x, start.y, end.x, end.y, linePaint);
        }

        // Draw corner points
        for (PointF p : points) {
            canvas.drawPoint(p.x, p.y, pointPaint);
        }
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        float x = event.getX();
        float y = event.getY();

        switch (event.getAction()) {
            case MotionEvent.ACTION_DOWN:
                selectedPointIndex = getNearestPoint(x, y);
                return selectedPointIndex != -1;

            case MotionEvent.ACTION_MOVE:
                if (selectedPointIndex != -1) {
                    // Update point position
                    points.get(selectedPointIndex).set(x, y);
                    invalidate();

                    // Notify listener (MVVM Flow)
                    if (listener != null) {
                        listener.onPointsChanged(new ArrayList<>(points));
                    }
                }
                break;

            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                selectedPointIndex = -1;
                break;
        }
        return true;
    }

    /**
     * Finds the index of the point nearest to the given touch coordinates within the threshold.
     * @param x The x-coordinate of the touch.
     * @param y The y-coordinate of the touch.
     * @return The index of the nearest point, or -1 if no point is within the {@link #TOUCH_THRESHOLD}.
     */
    private int getNearestPoint(float x, float y) {
        int nearest = -1;
        double minDistance = TOUCH_THRESHOLD;
        for (int i = 0; i < points.size(); i++) {
            double dist = Math.sqrt(Math.pow(x - points.get(i).x, 2) + Math.pow(y - points.get(i).y, 2));
            if (dist < minDistance) {
                minDistance = dist;
                nearest = i;
            }
        }
        return nearest;
    }
}
