package com.termux.app.feenty;

import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

/**
 * The backdrop behind the terminal: a soft fall of light and a very faint Feenty mark. It stays
 * quiet so that terminal output is always the easiest thing to read.
 */
public final class FeentyBackdrop extends Drawable {

    private final Paint mLight = new Paint(Paint.DITHER_FLAG);
    private final Paint mMark = new Paint(Paint.ANTI_ALIAS_FLAG);

    public FeentyBackdrop() {
        mMark.setColor(0x08FFFFFF);
    }

    @Override
    protected void onBoundsChange(Rect bounds) {
        mLight.setShader(new LinearGradient(0, bounds.top, 0, bounds.bottom,
            new int[]{0xFF1D232E, 0xFF161A21, 0xFF12151B},
            new float[]{0f, 0.5f, 1f}, Shader.TileMode.CLAMP));
    }

    @Override
    public void draw(@NonNull Canvas canvas) {
        Rect bounds = getBounds();
        canvas.drawRect(bounds, mLight);

        // The mark is designed on a 31 x 40 grid, the same shape as the app icon
        float unit = Math.min(bounds.width(), bounds.height()) * 0.44f / 31f;
        float left = bounds.exactCenterX() - 15.5f * unit;
        float top = bounds.top + bounds.height() * 0.40f - 20f * unit;
        block(canvas, left, top, unit, 0, 8, 8, 40);
        block(canvas, left, top, unit, 0, 0, 31, 8);
        block(canvas, left, top, unit, 13, 16, 27, 24);
    }

    private void block(Canvas canvas, float left, float top, float unit, int x1, int y1, int x2, int y2) {
        canvas.drawRect(left + x1 * unit, top + y1 * unit, left + x2 * unit, top + y2 * unit, mMark);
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
