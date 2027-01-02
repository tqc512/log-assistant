package com.logassistant.app.ui;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PointF;
import android.util.AttributeSet;
import android.view.animation.DecelerateInterpolator;

import androidx.annotation.Nullable;
import androidx.appcompat.widget.AppCompatImageButton;

import com.logassistant.app.R;

/** Discrete Material expressive settings button. It advances one polygon after each click. */
public final class DynamicSettingsButton extends AppCompatImageButton {
    private static final int POINTS = 24;
    private final Paint shapePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint outlinePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final float density;
    private ValueAnimator transition;
    private int fromShape;
    private int toShape;
    private float transitionProgress = 1f;
    private float rotation;

    public DynamicSettingsButton(Context context) { this(context, null); }

    public DynamicSettingsButton(Context context, @Nullable AttributeSet attrs) {
        this(context, attrs, androidx.appcompat.R.attr.imageButtonStyle);
    }

    public DynamicSettingsButton(Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        density = getResources().getDisplayMetrics().density;
        setBackgroundColor(Color.TRANSPARENT);
        setScaleType(ScaleType.CENTER_INSIDE);
        setPadding(dp(8), dp(8), dp(8), dp(8));
        setContentDescription(getContentDescription() == null ? "设置" : getContentDescription());
        setImageTintList(ColorStateList.valueOf(getResources().getColor(R.color.brand_primary, getContext().getTheme())));
        shapePaint.setColor(getResources().getColor(R.color.brand_primary_container, getContext().getTheme()));
        shapePaint.setStyle(Paint.Style.FILL);
        outlinePaint.setColor(getResources().getColor(R.color.brand_primary, getContext().getTheme()));
        outlinePaint.setStyle(Paint.Style.STROKE);
        outlinePaint.setStrokeWidth(dp(1.5f));
        outlinePaint.setAlpha(150);
        setSoundEffectsEnabled(true);
    }

    @Override public boolean performClick() {
        advanceShape();
        return super.performClick();
    }

    private void advanceShape() {
        if (transition != null) transition.cancel();
        fromShape = toShape;
        toShape = (toShape + 1) % 4;
        transitionProgress = 0f;
        rotation = 0f;
        transition = ValueAnimator.ofFloat(0f, 1f);
        transition.setDuration(360L);
        transition.setInterpolator(new DecelerateInterpolator(1.6f));
        transition.addUpdateListener(valueAnimator -> {
            transitionProgress = (float) valueAnimator.getAnimatedValue();
            rotation = transitionProgress * 360f;
            invalidate();
        });
        transition.addListener(new AnimatorListenerAdapter() {
            @Override public void onAnimationEnd(Animator animation) {
                transitionProgress = 1f;
                rotation = 0f;
                invalidate();
            }
        });
        transition.start();
    }

    @Override protected void onDetachedFromWindow() {
        if (transition != null) transition.cancel();
        super.onDetachedFromWindow();
    }

    @Override protected void onDraw(Canvas canvas) {
        float centerX = getWidth() / 2f;
        float centerY = getHeight() / 2f;
        float radius = Math.min(getWidth(), getHeight()) * 0.36f;
        canvas.save();
        canvas.rotate(rotation, centerX, centerY);
        drawMorphingShape(canvas, centerX, centerY, radius, fromShape, toShape, transitionProgress);
        super.onDraw(canvas);
        canvas.restore();
    }

    private void drawMorphingShape(Canvas canvas, float centerX, float centerY, float radius,
                                   int first, int second, float progress) {
        // The shape changes once during the turn, then stays still. This gives
        // the discrete step seen in the Android expressive startup animation.
        float eased = progress < 0.58f ? 0f : 1f;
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
            case 1: return 0.86f + 0.16f * (float) Math.cos(angle * 6d);
            case 2: return 0.88f + 0.14f * (float) Math.cos(angle * 5d);
            case 3: return 0.91f + 0.11f * (float) Math.cos(angle * 8d);
            default: return 1f;
        }
    }

    private static PointF midpoint(PointF first, PointF second) {
        return new PointF((first.x + second.x) / 2f, (first.y + second.y) / 2f);
    }

    private int dp(float value) { return Math.round(value * density); }
}
