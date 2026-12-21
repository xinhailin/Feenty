package com.termux.app.feenty;

import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

/**
 * The backdrop behind the terminal: night gradient, neon sun and perspective grid, scanlines and
 * HUD corners. Everything over the text area is faint so that terminal output stays readable.
 */
public final class CyberpunkBackground extends Drawable {

    /** Height of the horizon as a fraction of the screen, high enough to show above the keyboard. */
    private static final float HORIZON = 0.52f;

    private final float mDensity;
    private final Paint mSky = new Paint();
    private final Paint mSun = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint mLine = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint mFill = new Paint();

    public CyberpunkBackground(float density) {
        mDensity = density;
    }

    @Override
    protected void onBoundsChange(Rect bounds) {
        mSky.setShader(new LinearGradient(0, bounds.top, 0, bounds.bottom,
            new int[]{0xFF0A0616, 0xFF140A2E, 0xFF0A0616},
            new float[]{0f, HORIZON, 1f}, Shader.TileMode.CLAMP));

        float horizon = bounds.top + bounds.height() * HORIZON;
        float radius = bounds.width() * 0.28f;
        mSun.setShader(new LinearGradient(0, horizon - radius, 0, horizon,
            0x30F9F002, 0x30FF2BD6, Shader.TileMode.CLAMP));
    }

    @Override
    public void draw(@NonNull Canvas canvas) {
        Rect bounds = getBounds();
        float width = bounds.width();
        float height = bounds.height();
        float horizon = bounds.top + height * HORIZON;
        float center = bounds.exactCenterX();

        canvas.drawRect(bounds, mSky);

        // Setting sun, cut by dark slits
        float radius = width * 0.28f;
        canvas.drawArc(new RectF(center - radius, horizon - radius, center + radius, horizon + radius),
            180, 180, true, mSun);
        mFill.setColor(0xFF130A2B);
        for (int i = 1; i <= 4; i++) {
            float y = horizon - radius * 0.13f * i;
            float thickness = (5 - i) * mDensity;
            canvas.drawRect(center - radius, y, center + radius, y + thickness, mFill);
        }

        // Horizon and floor grid
        mLine.setStrokeWidth(2 * mDensity);
        mLine.setColor(0x66FF2BD6);
        canvas.drawLine(bounds.left, horizon, bounds.right, horizon, mLine);

        mLine.setStrokeWidth(mDensity);
        mLine.setColor(0x2600F0FF);
        for (int i = -8; i <= 8; i++) {
            canvas.drawLine(center + i * width * 0.03f, horizon, center + i * width * 0.24f, bounds.bottom, mLine);
        }
        mLine.setColor(0x26FF2BD6);
        for (float offset = 8 * mDensity; offset < bounds.bottom - horizon; offset *= 1.45f) {
            canvas.drawLine(bounds.left, horizon + offset, bounds.right, horizon + offset, mLine);
        }

        // Scanlines
        mFill.setColor(0x22000000);
        for (float y = bounds.top; y < bounds.bottom; y += 4 * mDensity) {
            canvas.drawRect(bounds.left, y, bounds.right, y + mDensity, mFill);
        }

        // HUD corner brackets
        float inset = 4 * mDensity;
        float arm = 22 * mDensity;
        mLine.setStrokeWidth(2 * mDensity);
        mLine.setColor(0x8800F0FF);
        corner(canvas, bounds.left + inset, bounds.top + inset, arm, arm);
        corner(canvas, bounds.right - inset, bounds.bottom - inset, -arm, -arm);
        mLine.setColor(0x88FF2BD6);
        corner(canvas, bounds.right - inset, bounds.top + inset, -arm, arm);
        corner(canvas, bounds.left + inset, bounds.bottom - inset, arm, -arm);
    }

    private void corner(Canvas canvas, float x, float y, float dx, float dy) {
        canvas.drawLine(x, y, x + dx, y, mLine);
        canvas.drawLine(x, y, x, y + dy, mLine);
    }

    @Override
    public void setAlpha(int alpha) {}

    @Override
    public void setColorFilter(@Nullable ColorFilter colorFilter) {}

    @Override
    public int getOpacity() {
        return PixelFormat.OPAQUE;
    }

}
