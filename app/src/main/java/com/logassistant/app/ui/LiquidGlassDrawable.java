package com.logassistant.app.ui;

import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;

/**
 * Compatibility rendering for the KernelSU-style floating bar. On API 23-32 this gives a
 * frosted, highlighted surface. Newer devices can add a platform blur without changing state.
 */
final class LiquidGlassDrawable extends Drawable {
    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint edge = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint capsule = new Paint(Paint.ANTI_ALIAS_FLAG);
    private int selectedIndex;

    LiquidGlassDrawable() {
        fill.setColor(Color.argb(232, 247, 249, 255));
        edge.setStyle(Paint.Style.STROKE);
        edge.setStrokeWidth(1.5f);
        edge.setColor(Color.argb(180, 36, 87, 214));
        capsule.setColor(Color.argb(55, 36, 87, 214));
    }

    void setSelectedIndex(int index) { selectedIndex = Math.max(0, Math.min(2, index)); invalidateSelf(); }

    @Override public void draw(Canvas canvas) {
        RectF bounds = new RectF(getBounds());
        float radius = Math.min(bounds.height() / 2f, 30f);
        canvas.drawRoundRect(bounds, radius, radius, fill);
        float cell = bounds.width() / 3f;
        RectF selected = new RectF(bounds.left + cell * selectedIndex + 4, bounds.top + 4, bounds.left + cell * (selectedIndex + 1) - 4, bounds.bottom - 4);
        canvas.drawRoundRect(selected, radius - 4, radius - 4, capsule);
        edge.setShader(new LinearGradient(0, bounds.top, 0, bounds.bottom, Color.argb(210, 255, 255, 255), Color.argb(85, 36, 87, 214), Shader.TileMode.CLAMP));
        canvas.drawRoundRect(bounds, radius, radius, edge);
        edge.setShader(null);
    }

    @Override public void setAlpha(int alpha) { fill.setAlpha(alpha); }
    @Override public void setColorFilter(android.graphics.ColorFilter filter) { fill.setColorFilter(filter); }
    @Override public int getOpacity() { return android.graphics.PixelFormat.TRANSLUCENT; }
}
