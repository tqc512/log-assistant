package com.logassistant.app.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.graphics.Path;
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
    private final Paint icon = new Paint(Paint.ANTI_ALIAS_FLAG);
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
        // The fallback uses gradients and simple paths only. Keeping it on the
        // hardware canvas avoids the software-layer hitch during horizontal drags.
        setLayerType(View.LAYER_TYPE_NONE, null);
        surface.setColor(Color.argb(224, 248, 250, 255));
        border.setStyle(Paint.Style.STROKE);
        border.setStrokeWidth(dp(1));
        border.setColor(Color.argb(145, 255, 255, 255));
        capsule.setColor(Color.argb(34, 36, 87, 214));
        text.setTextSize(dp(15));
        text.setTypeface(Typeface.create("sans", Typeface.BOLD));
        icon.setStyle(Paint.Style.STROKE);
        icon.setStrokeWidth(dp(2));
        icon.setStrokeCap(Paint.Cap.ROUND);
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
            int color = i == selectedIndex ? Color.rgb(28, 70, 173) : Color.rgb(82, 91, 111);
            text.setColor(color);
            Paint.FontMetrics fm = text.getFontMetrics();
            float baseline = bounds.centerY() + dp(14) - (fm.ascent + fm.descent) / 2f;
            drawFallbackIcon(canvas, i, bounds.left + cell * (i + .5f), bounds.centerY() - dp(10), color);
            canvas.drawText(labels[i], bounds.left + cell * (i + .5f), baseline, text);
        }
    }

    private void drawFallbackIcon(Canvas canvas, int index, float cx, float cy, int color) {
        icon.setColor(color);
        if (index == 0) {
            RectF arc = new RectF(cx - dp(9), cy - dp(9), cx + dp(9), cy + dp(9));
            canvas.drawArc(arc, 40, 285, false, icon);
            canvas.drawLine(cx - dp(9), cy, cx - dp(9), cy - dp(6), icon);
            canvas.drawLine(cx - dp(9), cy, cx - dp(3), cy, icon);
        } else if (index == 1) {
            canvas.drawCircle(cx, cy, dp(9), icon);
            canvas.drawLine(cx, cy, cx, cy - dp(6), icon);
            canvas.drawLine(cx, cy, cx + dp(5), cy + dp(3), icon);
        } else {
            icon.setStyle(Paint.Style.FILL);
            Path bolt = new Path();
            bolt.moveTo(cx + dp(2), cy - dp(11));
            bolt.lineTo(cx - dp(6), cy + dp(1));
            bolt.lineTo(cx - dp(1), cy + dp(1));
            bolt.lineTo(cx - dp(3), cy + dp(11));
            bolt.lineTo(cx + dp(7), cy - dp(3));
            bolt.lineTo(cx + dp(2), cy - dp(3));
            bolt.close();
            canvas.drawPath(bolt, icon);
            icon.setStyle(Paint.Style.STROKE);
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
