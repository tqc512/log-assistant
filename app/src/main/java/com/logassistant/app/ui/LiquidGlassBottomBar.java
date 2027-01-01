package com.logassistant.app.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.View;
import android.view.accessibility.AccessibilityNodeInfo;
import android.animation.ValueAnimator;
import android.view.animation.DecelerateInterpolator;

/**
 * Floating bottom navigation following the KernelSU FloatingBottomBar interaction model.
 * The exact Compose/AGSL component is vendored under third_party/LiquidGlassBar. This
 * Java view keeps the same drag, capsule-selection and glass-surface behavior on API 23.
 */
public final class LiquidGlassBottomBar extends View {
    public interface OnModeSelectedListener { void onModeSelected(int index); }

    private final Paint surface = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint border = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint capsule = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint text = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final String[] labels = {"过去", "未来", "现在"};
    private float density;
    private int selectedIndex;
    private float visualIndex;
    private float downX;
    private boolean dragging;
    private OnModeSelectedListener listener;

    public LiquidGlassBottomBar(Context context) { this(context, null); }
    public LiquidGlassBottomBar(Context context, AttributeSet attrs) { this(context, attrs, 0); }
    public LiquidGlassBottomBar(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        density = getResources().getDisplayMetrics().density;
        setFocusable(true);
        setClickable(true);
        setLayerType(View.LAYER_TYPE_SOFTWARE, null);
        surface.setColor(Color.argb(236, 248, 250, 255));
        border.setStyle(Paint.Style.STROKE);
        border.setStrokeWidth(dp(1));
        border.setColor(Color.argb(170, 255, 255, 255));
        capsule.setColor(Color.argb(42, 36, 87, 214));
        text.setTextSize(dp(15));
        text.setTypeface(Typeface.create("sans", Typeface.BOLD));
        setContentDescription("可拖动的过去、未来、现在模式栏");
    }

    public void setOnModeSelectedListener(OnModeSelectedListener listener) { this.listener = listener; }
    public void setSelectedIndex(int index) {
        int next = Math.max(0, Math.min(2, index));
        if (next == selectedIndex && visualIndex == next) return;
        float start = visualIndex;
        selectedIndex = next;
        ValueAnimator animator = ValueAnimator.ofFloat(start, next);
        animator.setDuration(220);
        animator.setInterpolator(new DecelerateInterpolator());
        animator.addUpdateListener(value -> {
            visualIndex = (float) value.getAnimatedValue();
            invalidate();
        });
        animator.start();
    }
    public int getSelectedIndex() { return selectedIndex; }

    @Override protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        RectF bounds = new RectF(dp(2), dp(2), getWidth() - dp(2), getHeight() - dp(2));
        float radius = Math.min(bounds.height() / 2f, dp(30));
        surface.setShader(new LinearGradient(0, bounds.top, 0, bounds.bottom, 0xF9FFFFFF, 0xEAF0F4FF, Shader.TileMode.CLAMP));
        canvas.drawRoundRect(bounds, radius, radius, surface);
        surface.setShader(null);
        float cell = bounds.width() / 3f;
        RectF selected = new RectF(bounds.left + cell * visualIndex + dp(5), bounds.top + dp(5), bounds.left + cell * (visualIndex + 1) - dp(5), bounds.bottom - dp(5));
        capsule.setShader(new LinearGradient(0, selected.top, 0, selected.bottom, 0x5CFFFFFF, 0x332457D6, Shader.TileMode.CLAMP));
        canvas.drawRoundRect(selected, radius - dp(5), radius - dp(5), capsule);
        capsule.setShader(null);
        canvas.drawRoundRect(bounds, radius, radius, border);
        text.setTextAlign(Paint.Align.CENTER);
        for (int i = 0; i < labels.length; i++) {
            text.setColor(i == selectedIndex ? Color.rgb(28, 70, 173) : Color.rgb(82, 91, 111));
            Paint.FontMetrics fm = text.getFontMetrics();
            float baseline = bounds.centerY() - (fm.ascent + fm.descent) / 2f;
            canvas.drawText(labels[i], bounds.left + cell * (i + .5f), baseline, text);
        }
    }

    @Override public boolean onTouchEvent(MotionEvent event) {
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                downX = event.getX();
                dragging = false;
                animate().scaleX(.985f).scaleY(.985f).setDuration(90).start();
                getParent().requestDisallowInterceptTouchEvent(true);
                choose(event.getX());
                return true;
            case MotionEvent.ACTION_MOVE:
                if (Math.abs(event.getX() - downX) > dp(4)) dragging = true;
                choose(event.getX());
                return true;
            case MotionEvent.ACTION_UP:
                getParent().requestDisallowInterceptTouchEvent(false);
                choose(event.getX());
                animate().scaleX(1f).scaleY(1f).setDuration(180).setInterpolator(new DecelerateInterpolator()).start();
                performClick();
                return true;
            case MotionEvent.ACTION_CANCEL:
                getParent().requestDisallowInterceptTouchEvent(false);
                animate().scaleX(1f).scaleY(1f).setDuration(180).start();
                return true;
            default:
                return true;
        }
    }

    private void choose(float x) {
        float width = Math.max(1f, getWidth());
        int next = Math.max(0, Math.min(2, (int) ((x / width) * 3f)));
        if (next == selectedIndex) return;
        setSelectedIndex(next);
        if (listener != null) listener.onModeSelected(next);
    }

    @Override public boolean performClick() { super.performClick(); return true; }

    @Override public void onInitializeAccessibilityNodeInfo(AccessibilityNodeInfo info) {
        super.onInitializeAccessibilityNodeInfo(info);
        info.setClassName("android.widget.TabWidget");
        info.setContentDescription("过去、未来、现在模式栏，当前为" + labels[selectedIndex]);
    }

    private float dp(float value) { return value * density; }
}
