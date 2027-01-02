package com.logassistant.app.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.View;
import android.view.HapticFeedbackConstants;
import android.view.SoundEffectConstants;
import android.view.accessibility.AccessibilityNodeInfo;

/**
 * Compact discrete time slider. The visual treatment follows the compact model-effort
 * selector pattern: one thin track, one thumb, and a single value label supplied by the
 * parent. Long press remains available for an exact custom number.
 */
public final class CompactRangeSlider extends View {
    public interface OnRangeChangeListener { void onRangeChanged(int value, boolean fromUser); }

    private final Paint inactiveTrack = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint activeTrack = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint thumb = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint thumbRing = new Paint(Paint.ANTI_ALIAS_FLAG);
    private int max = 25;
    private int progress = 1;
    private float downX;
    private float lastX;
    private long downAt;
    private boolean moved;
    private boolean longPressed;
    private final Runnable longPressRunnable = () -> {
        if (!moved && isPressed()) {
            longPressed = performLongClick();
        }
    };
    private OnRangeChangeListener listener;
    private int blue = Color.rgb(36, 87, 214);
    private float density;

    public CompactRangeSlider(Context context) { this(context, null); }
    public CompactRangeSlider(Context context, AttributeSet attrs) { this(context, attrs, 0); }
    public CompactRangeSlider(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        density = getResources().getDisplayMetrics().density;
        setFocusable(true);
        setClickable(true);
        setLayerType(View.LAYER_TYPE_SOFTWARE, null);
        inactiveTrack.setColor(Color.rgb(214, 220, 232));
        activeTrack.setColor(blue);
        thumb.setColor(Color.WHITE);
        thumb.setShadowLayer(dp(5), 0, dp(2), 0x55000000);
        thumbRing.setStyle(Paint.Style.STROKE);
        thumbRing.setStrokeWidth(dp(3));
        thumbRing.setColor(blue);
        setSoundEffectsEnabled(true);
    }

    public void setOnRangeChangeListener(OnRangeChangeListener listener) { this.listener = listener; }
    public void setMax(int max) { this.max = Math.max(1, max); progress = Math.min(progress, this.max); invalidate(); }
    public void setProgress(int progress) { this.progress = Math.max(0, Math.min(max, progress)); invalidate(); }
    public int getProgress() { return progress; }

    @Override protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float left = dp(12);
        float right = getWidth() - dp(12);
        float centerY = getHeight() / 2f;
        float trackHeight = dp(8);
        float radius = trackHeight / 2f;
        float thumbX = left + (right - left) * progress / (float) max;
        canvas.drawRoundRect(new RectF(left, centerY - radius, right, centerY + radius), radius, radius, inactiveTrack);
        canvas.drawRoundRect(new RectF(left, centerY - radius, thumbX, centerY + radius), radius, radius, activeTrack);
        float thumbRadius = isPressed() ? dp(16) : dp(14);
        canvas.drawCircle(thumbX, centerY, thumbRadius, thumb);
        canvas.drawCircle(thumbX, centerY, thumbRadius, thumbRing);
    }

    @Override public boolean onTouchEvent(MotionEvent event) {
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                downX = lastX = event.getX();
                downAt = System.currentTimeMillis();
                moved = false;
                longPressed = false;
                setPressed(true);
                postDelayed(longPressRunnable, 520);
                getParent().requestDisallowInterceptTouchEvent(true);
                return true;
            case MotionEvent.ACTION_MOVE:
                if (Math.abs(event.getX() - downX) > dp(5)) {
                    moved = true;
                    removeCallbacks(longPressRunnable);
                }
                lastX = event.getX();
                updateFromX(event.getX(), true);
                return true;
            case MotionEvent.ACTION_UP:
                removeCallbacks(longPressRunnable);
                getParent().requestDisallowInterceptTouchEvent(false);
                setPressed(false);
                if (!moved && !longPressed) {
                    long held = System.currentTimeMillis() - downAt;
                    if (held >= 520 && performLongClick()) return true;
                    updateFromX(event.getX(), true);
                }
                if (!longPressed) performClick();
                playSoundEffect(SoundEffectConstants.CLICK);
                performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK);
                return true;
            case MotionEvent.ACTION_CANCEL:
                removeCallbacks(longPressRunnable);
                setPressed(false);
                getParent().requestDisallowInterceptTouchEvent(false);
                return true;
            default:
                return true;
        }
    }

    private void updateFromX(float x, boolean fromUser) {
        float left = dp(12);
        float right = getWidth() - dp(12);
        float fraction = (x - left) / Math.max(1f, right - left);
        int next = Math.round(Math.max(0f, Math.min(1f, fraction)) * max);
        if (next == progress) return;
        progress = next;
        if (listener != null) listener.onRangeChanged(progress, fromUser);
        invalidate();
    }

    @Override public boolean performClick() { super.performClick(); return true; }

    @Override public void onInitializeAccessibilityNodeInfo(AccessibilityNodeInfo info) {
        super.onInitializeAccessibilityNodeInfo(info);
        info.setClassName("android.widget.SeekBar");
        info.setContentDescription("过去日志时间范围，可拖动，长按输入小时数");
        if (android.os.Build.VERSION.SDK_INT >=  rangeApi()) {
            info.setRangeInfo(AccessibilityNodeInfo.RangeInfo.obtain(AccessibilityNodeInfo.RangeInfo.RANGE_TYPE_INT, 0, max, progress));
        }
    }

    private int rangeApi() { return 19; }
    private float dp(float value) { return value * density; }
}
