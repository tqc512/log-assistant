package com.logassistant.app.ui;

import android.os.Bundle;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;

import androidx.appcompat.app.AppCompatActivity;

/**
 * App-owned edge back gesture. It keeps working when the platform predictive
 * back callback is unavailable or disabled by a vendor ROM.
 */
public abstract class PredictiveBackActivity extends AppCompatActivity {
    private float downX;
    private float downY;
    private boolean edgeTracking;
    private boolean edgeHandling;
    private int touchSlop;
    private int edgeWidth;
    private View gestureTarget;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        float density = getResources().getDisplayMetrics().density;
        touchSlop = ViewConfiguration.get(this).getScaledTouchSlop();
        edgeWidth = Math.round(32f * density);
    }

    @Override public boolean dispatchTouchEvent(MotionEvent event) {
        int action = event.getActionMasked();
        if (action == MotionEvent.ACTION_DOWN) {
            downX = event.getX();
            downY = event.getY();
            edgeTracking = downX <= edgeWidth;
            edgeHandling = false;
        }

        if (edgeTracking && !edgeHandling && action == MotionEvent.ACTION_MOVE) {
            float dx = event.getX() - downX;
            float dy = event.getY() - downY;
            if (dx > touchSlop && dx > Math.abs(dy) * 1.15f) {
                edgeHandling = true;
                cancelChildGesture(event);
                updateBackPreview(dx);
                return true;
            }
        }

        if (edgeHandling) {
            if (action == MotionEvent.ACTION_MOVE) {
                updateBackPreview(event.getX() - downX);
                return true;
            }
            if (action == MotionEvent.ACTION_UP) {
                finishBackGesture(event.getX() - downX);
                return true;
            }
            if (action == MotionEvent.ACTION_CANCEL) {
                cancelBackGesture();
                return true;
            }
            return true;
        }

        if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) {
            edgeTracking = false;
        }
        return super.dispatchTouchEvent(event);
    }

    private void cancelChildGesture(MotionEvent source) {
        MotionEvent cancel = MotionEvent.obtain(source);
        cancel.setAction(MotionEvent.ACTION_CANCEL);
        super.dispatchTouchEvent(cancel);
        cancel.recycle();
    }

    private View target() {
        if (gestureTarget == null) gestureTarget = findViewById(android.R.id.content);
        return gestureTarget;
    }

    private void updateBackPreview(float distance) {
        View target = target();
        if (target == null) return;
        float width = Math.max(1f, getResources().getDisplayMetrics().widthPixels);
        float progress = Math.max(0f, Math.min(1f, distance / width));
        target.setPivotX(0f);
        target.setTranslationX(Math.max(0f, distance));
        target.setScaleY(1f - progress * 0.018f);
        target.setAlpha(1f - progress * 0.035f);
    }

    private void finishBackGesture(float distance) {
        View target = target();
        float width = Math.max(1f, getResources().getDisplayMetrics().widthPixels);
        boolean complete = distance >= width * 0.28f;
        if (target == null) {
            if (complete) finish();
            edgeTracking = false;
            edgeHandling = false;
            return;
        }
        if (complete) {
            target.animate()
                    .translationX(width)
                    .scaleY(0.982f)
                    .alpha(0.96f)
                    .setDuration(180L)
                    .withEndAction(() -> {
                        finish();
                        overridePendingTransition(0, 0);
                    })
                    .start();
        } else {
            target.animate()
                    .translationX(0f)
                    .scaleY(1f)
                    .alpha(1f)
                    .setDuration(220L)
                    .start();
        }
        edgeTracking = false;
        edgeHandling = false;
    }

    private void cancelBackGesture() {
        View target = target();
        if (target != null) {
            target.animate().translationX(0f).scaleY(1f).alpha(1f).setDuration(220L).start();
        }
        edgeTracking = false;
        edgeHandling = false;
    }

    @Override protected void onDestroy() {
        View target = gestureTarget;
        if (target != null) target.animate().cancel();
        super.onDestroy();
    }
}
