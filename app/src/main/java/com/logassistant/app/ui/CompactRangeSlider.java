package com.logassistant.app.ui;

import android.content.Context;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.ViewConfiguration;

import com.google.android.material.slider.Slider;

/**
 * Material 3 discrete slider shared by every time mode.
 * The base Slider supplies the touch target, halo and edge insets so the thumb
 * remains fully visible at both ends on narrow screens.
 */
public final class CompactRangeSlider extends Slider {
    public interface OnRangeChangeListener {
        void onRangeChanged(int value, boolean fromUser);
    }

    private int max = 25;
    private OnRangeChangeListener listener;
    private float downX;
    private boolean moved;
    private boolean longPressed;
    private final Runnable longPressRunnable = () -> {
        if (!moved && isPressed()) longPressed = performLongClick();
    };

    public CompactRangeSlider(Context context) {
        this(context, null);
    }

    public CompactRangeSlider(Context context, AttributeSet attrs) {
        this(context, attrs, com.google.android.material.R.attr.sliderStyle);
    }

    public CompactRangeSlider(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        setValueFrom(0f);
        setValueTo(max);
        setStepSize(1f);
        addOnChangeListener((slider, value, fromUser) -> {
            if (listener != null) listener.onRangeChanged(Math.round(value), fromUser);
        });
        setSoundEffectsEnabled(true);
    }

    public void setOnRangeChangeListener(OnRangeChangeListener listener) {
        this.listener = listener;
    }

    public void setMax(int max) {
        this.max = Math.max(1, max);
        setValueTo(this.max);
        if (getValue() > this.max) setValue(this.max);
    }

    public void setProgress(int progress) {
        setValue(Math.max(0, Math.min(max, progress)));
    }

    public int getProgress() {
        return Math.round(getValue());
    }

    @Override public boolean onTouchEvent(MotionEvent event) {
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                downX = event.getX();
                moved = false;
                longPressed = false;
                postDelayed(longPressRunnable, ViewConfiguration.getLongPressTimeout());
                break;
            case MotionEvent.ACTION_MOVE:
                if (Math.abs(event.getX() - downX) > ViewConfiguration.get(getContext()).getScaledTouchSlop()) {
                    moved = true;
                    removeCallbacks(longPressRunnable);
                }
                break;
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                removeCallbacks(longPressRunnable);
                break;
            default:
                break;
        }
        return super.onTouchEvent(event);
    }
}
