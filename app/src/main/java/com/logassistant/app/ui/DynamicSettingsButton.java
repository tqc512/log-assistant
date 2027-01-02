package com.logassistant.app.ui;

import android.animation.ValueAnimator;
import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PointF;
import android.util.AttributeSet;
import android.view.animation.LinearInterpolator;

import androidx.annotation.Nullable;
import androidx.appcompat.widget.AppCompatImageButton;

import com.logassistant.app.R;

/**
 * A small Material 3 Expressive settings control inspired by Android's
 * animated startup shapes. The soft polygon rotates while morphing through
 * several restrained rounded forms behind the settings glyph.
 */
public final class DynamicSettingsButton extends AppCompatImageButton {
    private static final int POINTS = 24;
    private final Paint shapePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint outlinePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final ValueAnimator animator;
    private final float density;
    private float progress;

    public DynamicSettingsButton(Context context) {
        this(context, null);
    }

    public DynamicSettingsButton(Context context, @Nullable AttributeSet attrs) {
        this(context, attrs, androidx.appcompat.R.attr.imageButtonStyle);
    }

    public DynamicSettingsButton(Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        density = getResources().getDisplayMetrics().density;
        setBackgroundColor(Color.TRANSPARENT);
        setScaleType(ScaleType.CENTER_INSIDE);
        setPadding(dp(5), dp(5), dp(5), dp(5));
        setContentDescription(getContentDescription() == null ? "设置" : getContentDescription());
        setImageTintList(ColorStateList.valueOf(getResources().getColor(R.color.brand_primary, getContext().getTheme())));
        shapePaint.setColor(getResources().getColor(R.color.brand_primary_container, getContext().getTheme()));
        shapePaint.setStyle(Paint.Style.FILL);
        outlinePaint.setColor(getResources().getColor(R.color.brand_primary, getContext().getTheme()));
        outlinePaint.setStyle(Paint.Style.STROKE);
        outlinePaint.setStrokeWidth(dp(2));
        outlinePaint.setAlpha(190);
        animator = ValueAnimator.ofFloat(0f, 1f);
        animator.setDuration(2600L);
        animator.setRepeatCount(ValueAnimator.INFINITE);
        animator.setInterpolator(new LinearInterpolator());
        animator.addUpdateListener(valueAnimator -> {
            progress = (float) valueAnimator.getAnimatedValue();
            invalidate();
        });
    }

    @Override protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        if (!animator.isStarted()) animator.start();
    }

    @Override protected void onDetachedFromWindow() {
        animator.cancel();
        super.onDetachedFromWindow();
    }

    @Override public boolean performClick() {
        // Keep the current animation phase. Resetting to zero made every tap
        // flash back to the circle before the next polygon appeared.
        if (!animator.isStarted()) animator.start();
        invalidate();
        return super.performClick();
    }

    @Override protected void onDraw(Canvas canvas) {
        float centerX = getWidth() / 2f;
        float centerY = getHeight() / 2f;
        float radius = Math.min(getWidth(), getHeight()) * 0.45f;
        drawMorphingShape(canvas, centerX, centerY, radius, progress);
        canvas.save();
        canvas.rotate(progress * 360f, centerX, centerY);
        super.onDraw(canvas);
        canvas.restore();
    }

    private void drawMorphingShape(Canvas canvas, float centerX, float centerY, float radius, float value) {
        float phase = value * 4f;
        int first = ((int) Math.floor(phase)) % 4;
        int second = (first + 1) % 4;
        float local = phase - (float) Math.floor(phase);
        float eased = local * local * (3f - 2f * local);
        PointF[] vertices = new PointF[POINTS];
        for (int index = 0; index < POINTS; index++) {
            double angle = -Math.PI / 2d + index * Math.PI * 2d / POINTS;
            float firstRadius = radius * radiusFactor(first, angle);
            float secondRadius = radius * radiusFactor(second, angle);
            float currentRadius = firstRadius + (secondRadius - firstRadius) * eased;
            vertices[index] = new PointF(
                    centerX + (float) Math.cos(angle) * currentRadius,
                    centerY + (float) Math.sin(angle) * currentRadius
            );
        }

        Path path = new Path();
        PointF start = midpoint(vertices[POINTS - 1], vertices[0]);
        path.moveTo(start.x, start.y);
        for (int index = 0; index < POINTS; index++) {
            PointF current = vertices[index];
            PointF next = vertices[(index + 1) % POINTS];
            PointF midpoint = midpoint(current, next);
            path.quadTo(current.x, current.y, midpoint.x, midpoint.y);
        }
        path.close();
        canvas.drawPath(path, shapePaint);
        canvas.drawPath(path, outlinePaint);
    }

    private float radiusFactor(int shape, double angle) {
        switch (shape) {
            case 1:
                return 0.84f + 0.20f * (float) Math.cos(angle * 6d);
            case 2:
                return 0.86f + 0.18f * (float) Math.cos(angle * 8d);
            case 3:
                return 0.92f + 0.16f * (float) Math.cos(angle * 10d);
            default:
                return 1f;
        }
    }

    private static PointF midpoint(PointF first, PointF second) {
        return new PointF((first.x + second.x) / 2f, (first.y + second.y) / 2f);
    }

    private int dp(int value) {
        return Math.round(value * density);
    }
}
