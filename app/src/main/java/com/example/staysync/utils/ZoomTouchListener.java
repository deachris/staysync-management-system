package com.example.staysync.utils;

import android.content.Context;
import android.graphics.Matrix;
import android.graphics.PointF;
import android.graphics.drawable.Drawable;
import android.view.GestureDetector;
import android.view.MotionEvent;
import android.view.ScaleGestureDetector;
import android.view.View;
import android.widget.ImageView;

public class ZoomTouchListener implements View.OnTouchListener {

    private final Matrix matrix = new Matrix();
    private final Matrix savedMatrix = new Matrix();
    private final ScaleGestureDetector scaleDetector;
    private final GestureDetector gestureDetector;
    private final ImageView imageView;

    private static final int NONE = 0;
    private static final int DRAG = 1;
    private static final int ZOOM = 2;
    private int mode = NONE;

    private final PointF start = new PointF();
    private final PointF mid = new PointF();
    private float oldDist = 1f;

    private float currentScale = 1.0f;
    private static final float MIN_SCALE = 1.0f;
    private static final float MAX_SCALE = 4.0f;

    public ZoomTouchListener(Context context, ImageView imageView, Runnable onSingleTap) {
        this.imageView = imageView;
        this.imageView.setScaleType(ImageView.ScaleType.MATRIX);

        scaleDetector = new ScaleGestureDetector(context, new ScaleGestureDetector.SimpleOnScaleGestureListener() {
            @Override
            public boolean onScale(ScaleGestureDetector detector) {
                float scaleFactor = detector.getScaleFactor();
                float newScale = currentScale * scaleFactor;
                if (newScale < MIN_SCALE) {
                    scaleFactor = MIN_SCALE / currentScale;
                    currentScale = MIN_SCALE;
                } else if (newScale > MAX_SCALE) {
                    scaleFactor = MAX_SCALE / currentScale;
                    currentScale = MAX_SCALE;
                } else {
                    currentScale = newScale;
                }
                matrix.postScale(scaleFactor, scaleFactor, detector.getFocusX(), detector.getFocusY());
                imageView.setImageMatrix(matrix);
                return true;
            }
        });

        gestureDetector = new GestureDetector(context, new GestureDetector.SimpleOnGestureListener() {
            @Override
            public boolean onSingleTapConfirmed(MotionEvent e) {
                if (onSingleTap != null) {
                    onSingleTap.run();
                }
                return true;
            }

            @Override
            public boolean onDoubleTap(MotionEvent e) {
                if (currentScale > MIN_SCALE + 0.1f) {
                    resetMatrix(imageView);
                } else {
                    currentScale = 2.5f;
                    matrix.postScale(2.5f, 2.5f, e.getX(), e.getY());
                    imageView.setImageMatrix(matrix);
                }
                return true;
            }
        });
    }

    public void resetMatrix(ImageView view) {
        currentScale = 1.0f;
        matrix.reset();
        if (view != null && view.getDrawable() != null) {
            float viewWidth = view.getWidth();
            float viewHeight = view.getHeight();
            Drawable drawable = view.getDrawable();
            float drawableWidth = drawable.getIntrinsicWidth();
            float drawableHeight = drawable.getIntrinsicHeight();

            if (viewWidth > 0 && viewHeight > 0 && drawableWidth > 0 && drawableHeight > 0) {
                float scale = Math.min(viewWidth / drawableWidth, viewHeight / drawableHeight);
                float dx = (viewWidth - drawableWidth * scale) / 2f;
                float dy = (viewHeight - drawableHeight * scale) / 2f;
                matrix.setScale(scale, scale);
                matrix.postTranslate(dx, dy);
            }
        }
        if (view != null) {
            view.setImageMatrix(matrix);
        }
    }

    @Override
    public boolean onTouch(View v, MotionEvent event) {
        gestureDetector.onTouchEvent(event);
        scaleDetector.onTouchEvent(event);

        if (currentScale > MIN_SCALE + 0.05f) {
            if (v.getParent() != null) {
                v.getParent().requestDisallowInterceptTouchEvent(true);
            }
        } else {
            if (v.getParent() != null) {
                v.getParent().requestDisallowInterceptTouchEvent(false);
            }
        }

        switch (event.getAction() & MotionEvent.ACTION_MASK) {
            case MotionEvent.ACTION_DOWN:
                savedMatrix.set(matrix);
                start.set(event.getX(), event.getY());
                mode = DRAG;
                break;

            case MotionEvent.ACTION_POINTER_DOWN:
                oldDist = spacing(event);
                if (oldDist > 10f) {
                    savedMatrix.set(matrix);
                    midPoint(mid, event);
                    mode = ZOOM;
                }
                break;

            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_POINTER_UP:
                mode = NONE;
                break;

            case MotionEvent.ACTION_MOVE:
                if (mode == DRAG && currentScale > MIN_SCALE + 0.05f) {
                    matrix.set(savedMatrix);
                    matrix.postTranslate(event.getX() - start.x, event.getY() - start.y);
                    imageView.setImageMatrix(matrix);
                }
                break;
        }
        return true;
    }

    private float spacing(MotionEvent event) {
        float x = event.getX(0) - event.getX(1);
        float y = event.getY(0) - event.getY(1);
        return (float) Math.sqrt(x * x + y * y);
    }

    private void midPoint(PointF point, MotionEvent event) {
        float x = event.getX(0) + event.getX(1);
        float y = event.getY(0) + event.getY(1);
        point.set(x / 2, y / 2);
    }
}