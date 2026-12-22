package com.termux.app.feenty;

import android.content.res.Resources;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.RadialGradient;
import android.graphics.Rect;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.termux.shared.theme.FeentyStyle;

/**
 * The artwork behind the terminal, one scene per style. It is drawn in code so that it is sharp on
 * any screen, once per size into a bitmap.
 *
 * Scenes are laid out on a canvas 540 units wide. Positions that matter are measured up from the
 * bottom of the terminal area, just above the extra keys. The tallest height seen is used, so the
 * scene stays where it is when the soft keyboard opens.
 */
public final class FeentyBackdrop extends Drawable {

    private final FeentyStyle mStyle;
    private Bitmap mBitmap;
    private int mWidth, mHeight;

    public FeentyBackdrop(FeentyStyle style) {
        mStyle = style;
    }

    public FeentyStyle getStyle() {
        return mStyle;
    }

    @Override
    protected void onBoundsChange(Rect bounds) {
        if (bounds.width() != mWidth) {
            mWidth = bounds.width();
            mHeight = 0;
            mBitmap = null;
        }
        if (bounds.height() > mHeight) {
            mHeight = bounds.height();
            mBitmap = null;
        }
    }

    @Override
    public void draw(@NonNull Canvas canvas) {
        if (mWidth <= 0 || mHeight <= 0) return;
        if (mBitmap == null) mBitmap = render(mWidth, mHeight);
        canvas.drawBitmap(mBitmap, getBounds().left, getBounds().top, null);
    }

    private Bitmap render(int width, int height) {
        Bitmap bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);

        // Room taken by the extra keys and navigation bar
        float bottomPx = height - 112 * Resources.getSystem().getDisplayMetrics().density;
        float unit = Math.min(width, bottomPx * 0.62f) / 540f;
        canvas.scale(unit, unit);

        float w = width / unit, h = height / unit, bottom = bottomPx / unit;
        switch (mStyle) {
            case CONTOUR:
                contour(canvas, w, h, bottom);
                break;
            case SILK:
                silk(canvas, w, h, bottom);
                break;
            default:
                dusk(canvas, w, h, bottom);
        }
        return bitmap;
    }

    private static Paint paint() {
        return new Paint(Paint.ANTI_ALIAS_FLAG | Paint.DITHER_FLAG);
    }

    private static void fill(Canvas canvas, float w, float h, Shader shader) {
        Paint paint = paint();
        paint.setShader(shader);
        canvas.drawRect(0, 0, w, h, paint);
    }

    private static Shader vertical(float y0, float y1, int[] colors, float[] stops) {
        return new LinearGradient(0, y0, 0, y1, colors, stops, Shader.TileMode.CLAMP);
    }

    /** A soft round light fading to nothing. */
    private static void glow(Canvas canvas, float w, float h, float x, float y, float radius, int color) {
        fill(canvas, w, h, new RadialGradient(x, y, radius, color, color & 0x00FFFFFF, Shader.TileMode.CLAMP));
    }

    private void dusk(Canvas canvas, float w, float h, float bottom) {
        fill(canvas, w, h, vertical(0, bottom,
            new int[]{0xFF11152A, 0xFF1C1D3A, 0xFF3B2A4C, 0xFF6C4256, 0xFF9C6256},
            new float[]{0f, .38f, .58f, .72f, .82f}));

        // Stars, the same every time
        Paint star = paint();
        long[] seed = {7};
        float sky = Math.min(420, bottom * .4f);
        for (int i = 0; i < 70; i++) {
            float alpha = .08f + next(seed) * .22f;
            float x = next(seed) * w;
            float y = next(seed) * sky;
            float radius = .5f + next(seed) * .8f;
            star.setColor(((int) (alpha * 255) << 24) | 0x00FFF0E6);
            canvas.drawCircle(x, y, radius, star);
        }

        float sunX = w * 370 / 540;
        glow(canvas, w, h, sunX, bottom - 284, 220, 0x4DFFC8A0);
        Paint sun = paint();
        sun.setShader(vertical(bottom - 342, bottom - 232, new int[]{0xFFE6B597, 0xFFC98069}, null));
        canvas.drawCircle(sunX, bottom - 270, 44, sun);

        ridge(canvas, w, h, bottom, bottom - 206, 96, .0092f, .021f, 1.1f, 0xFF6D4560, 0xFF3A2B48);
        ridge(canvas, w, h, bottom, bottom - 148, 80, .0121f, .027f, 3.4f, 0xFF46324F, 0xFF272139);
        ridge(canvas, w, h, bottom, bottom - 88, 66, .0083f, .031f, 5.2f, 0xFF2A2440, 0xFF191829);
        ridge(canvas, w, h, bottom, bottom - 32, 40, .0150f, .036f, .4f, 0xFF181829, 0xFF11121F);
    }

    private static float next(long[] seed) {
        seed[0] = (seed[0] * 16807) % 2147483647L;
        return seed[0] / 2147483647f;
    }

    /** One line of mountains, built from two waves. */
    private void ridge(Canvas canvas, float w, float h, float bottom, float base, float amplitude,
                       float wide, float narrow, float phase, int top, int low) {
        Path path = new Path();
        path.moveTo(0, h);
        for (float x = 0; x <= w + 4; x += 4) {
            float y = (float) (base
                - amplitude * (.62 * Math.abs(Math.sin(x * wide + phase)) + .38 * Math.sin(x * narrow + phase * 2.3))
                - 3 * Math.sin(x * .11 + phase));
            path.lineTo(x, y);
        }
        path.lineTo(w + 4, h);
        path.close();
        Paint paint = paint();
        paint.setShader(vertical(base - amplitude, bottom, new int[]{top, low}, null));
        canvas.drawPath(path, paint);
    }

    private void contour(Canvas canvas, float w, float h, float bottom) {
        fill(canvas, w, h, new LinearGradient(0, 0, w * .4f, bottom,
            new int[]{0xFF10191C, 0xFF132225, 0xFF0E1719}, new float[]{0f, .55f, 1f}, Shader.TileMode.CLAMP));
        glow(canvas, w, h, w * 450 / 540, bottom - 232, 480, 0x4D408074);
        glow(canvas, w, h, 30, 150, 380, 0x1AC4A064);

        // Height of an invented landscape at every grid point, then a line around each level
        float step = 6;
        int columns = (int) Math.ceil(w / step), rows = (int) Math.ceil(h / step);
        float[][] field = new float[columns + 1][rows + 1];
        for (int i = 0; i <= columns; i++)
            for (int j = 0; j <= rows; j++) {
                double x = i * step, y = j * step;
                field[i][j] = (float) (noise(x / 190 + 3.2, y / 190 + 1.7) + .34 * noise(x / 88 + 9, y / 88 + 4));
            }

        Paint line = paint();
        line.setStyle(Paint.Style.STROKE);
        line.setStrokeCap(Paint.Cap.ROUND);
        float[] corner = new float[4];
        float[] points = new float[8];
        for (int k = 0; k < 16; k++) {
            float level = .2f + k * .064f;
            boolean major = k % 4 == 1;
            line.setColor(major ? 0x42DBC08C : 0x1C92BEB0);
            line.setStrokeWidth(major ? 1.3f : 1f);
            Path path = new Path();
            for (int i = 0; i < columns; i++) {
                for (int j = 0; j < rows; j++) {
                    corner[0] = field[i][j];
                    corner[1] = field[i + 1][j];
                    corner[2] = field[i + 1][j + 1];
                    corner[3] = field[i][j + 1];
                    int count = 0;
                    for (int edge = 0; edge < 4; edge++) {
                        float a = corner[edge], b = corner[(edge + 1) % 4];
                        if ((a < level) == (b < level)) continue;
                        float t = (level - a) / (b - a);
                        float x0 = (i + (edge == 1 || edge == 2 ? 1 : 0)) * step;
                        float y0 = (j + (edge >= 2 ? 1 : 0)) * step;
                        float x1 = (i + (edge == 0 || edge == 1 ? 1 : 0)) * step;
                        float y1 = (j + (edge == 1 || edge == 2 ? 1 : 0)) * step;
                        points[count++] = x0 + (x1 - x0) * t;
                        points[count++] = y0 + (y1 - y0) * t;
                    }
                    for (int p = 0; p + 3 < count; p += 4) {
                        path.moveTo(points[p], points[p + 1]);
                        path.lineTo(points[p + 2], points[p + 3]);
                    }
                }
            }
            canvas.drawPath(path, line);
        }
    }

    private static double hash(double i, double j) {
        double n = Math.sin(i * 127.1 + j * 311.7) * 43758.5453;
        return n - Math.floor(n);
    }

    /** Smooth value noise between 0 and 1. */
    private static double noise(double x, double y) {
        double i = Math.floor(x), j = Math.floor(y);
        double u = x - i, v = y - j;
        u = u * u * (3 - 2 * u);
        v = v * v * (3 - 2 * v);
        return (hash(i, j) * (1 - u) + hash(i + 1, j) * u) * (1 - v)
            + (hash(i, j + 1) * (1 - u) + hash(i + 1, j + 1) * u) * v;
    }

    private void silk(Canvas canvas, float w, float h, float bottom) {
        fill(canvas, w, h, vertical(0, bottom,
            new int[]{0xFF101427, 0xFF131A31, 0xFF10132A}, new float[]{0f, .6f, 1f}));
        glow(canvas, w, h, w, bottom - 412, 430, 0x5C785AC8);
        glow(canvas, w, h, 0, bottom - 132, 420, 0x5732A0AA);

        ribbon(canvas, w, bottom - 132, bottom - 412, bottom - 12, bottom - 472, 90,
            new int[]{0xFF4FD1C5, 0xFF7AA2F7, 0xFFC099FF}, 46, .42f);
        ribbon(canvas, w, bottom - 272, bottom - 52, bottom - 422, bottom - 232, 70,
            new int[]{0xFF7AA2F7, 0xFFC099FF, 0xFFF2A7C3}, 34, .26f);
    }

    /** Many thin curves next to each other, brightest in the middle of the band. */
    private void ribbon(Canvas canvas, float w, float start, float control1, float control2, float end,
                        float spread, int[] colors, int strands, float strength) {
        Paint paint = paint();
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(1);
        paint.setShader(new LinearGradient(0, 0, w, 0, colors, new float[]{0f, .55f, 1f}, Shader.TileMode.CLAMP));
        for (int i = 0; i < strands; i++) {
            float t = i / (float) (strands - 1);
            paint.setAlpha((int) (255 * strength * (.25 + Math.sin(t * Math.PI) * .75)));
            Path path = new Path();
            path.moveTo(-30, start + t * spread);
            path.cubicTo(w * 150 / 540, control1 + t * spread * 2.6f, w * 330 / 540, control2 - t * spread * 1.4f,
                w + 30, end + t * spread * .5f);
            canvas.drawPath(path, paint);
        }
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
