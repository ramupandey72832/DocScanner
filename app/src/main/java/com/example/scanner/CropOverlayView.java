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

public class CropOverlayView extends View {
    private final Paint linePaint = new Paint();
    private final Paint pointPaint = new Paint();
    private final List<PointF> points = new ArrayList<>();
    private int selectedPointIndex = -1;
    private static final float TOUCH_THRESHOLD = 80f; // Increased for better UX

    // MVVM Callback to notify the ViewModel/Activity of changes
    public interface OnPointsChangeListener {
        void onPointsChanged(List<PointF> points);
    }
    private OnPointsChangeListener listener;

    public CropOverlayView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init();
    }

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

    public void setOnPointsChangeListener(OnPointsChangeListener listener) {
        this.listener = listener;
    }

    public void setPoints(List<PointF> newPoints) {
        if (newPoints == null || newPoints.isEmpty()) return;
        this.points.clear();
        this.points.addAll(newPoints);
        invalidate();
    }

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