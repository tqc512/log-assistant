package com.logassistant.app.ui;

import android.content.Context;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.View;
import android.view.animation.OvershootInterpolator;
import android.widget.ScrollView;

/**
 * ScrollView with a restrained elastic edge pull. Normal scrolling stays native, while
 * pulling beyond the first or last row moves the content a little and springs it back.
 */
public final class SpringScrollView extends ScrollView {
    private float lastY;
    private float edgeOffset;
    private boolean edgePulling;
    private final OvershootInterpolator spring = new OvershootInterpolator(1.15f);

    public SpringScrollView(Context context) { super(context); configure(); }
    public SpringScrollView(Context context, AttributeSet attrs) { super(context, attrs); configure(); }
    public SpringScrollView(Context context, AttributeSet attrs, int defStyleAttr) { super(context, attrs, defStyleAttr); configure(); }

    private void configure() {
        setOverScrollMode(OVER_SCROLL_ALWAYS);
        setClipToPadding(false);
        setFillViewport(true);
    }

    @Override public boolean onTouchEvent(MotionEvent event) {
        View child = getChildCount() == 0 ? null : getChildAt(0);
        if (child == null) return super.onTouchEvent(event);
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                lastY = event.getY();
                edgeOffset = 0f;
                edgePulling = false;
                return super.onTouchEvent(event);
            case MotionEvent.ACTION_MOVE:
                float y = event.getY();
                float dy = y - lastY;
                lastY = y;
                boolean atTop = getScrollY() <= 0 && dy > 0;
                boolean atBottom = getScrollY() >= Math.max(0, child.getHeight() - getHeight()) && dy < 0;
                if (edgePulling || atTop || atBottom) {
                    edgePulling = true;
                    edgeOffset = clamp(edgeOffset + dy * 0.34f, -getHeight() * 0.22f, getHeight() * 0.22f);
                    child.setTranslationY(edgeOffset);
                    return true;
                }
                return super.onTouchEvent(event);
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                if (edgePulling) {
                    edgePulling = false;
                    child.animate().translationY(0f).setDuration(360).setInterpolator(spring).start();
                    edgeOffset = 0f;
                    return true;
                }
                return super.onTouchEvent(event);
            default:
                return super.onTouchEvent(event);
        }
    }

    private static float clamp(float value, float min, float max) {
        return Math.max(min, Math.min(max, value));
    }
}
