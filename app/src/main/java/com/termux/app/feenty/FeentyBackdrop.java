package com.termux.app.feenty;

import android.content.res.Resources;
import android.graphics.Bitmap;
import android.graphics.BlurMaskFilter;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.RadialGradient;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;
import android.os.SystemClock;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.termux.shared.theme.FeentyStyle;

/**
 * The artwork behind the terminal, one scene per style. It is drawn in code so that it is sharp on
 * any screen, once per size into a bitmap. The Pixel style is the exception: its {@link PixelWorld}
 * moves, a new frame a few times a second for as long as it is on screen.
 *
 * Scenes are laid out on a canvas 540 units wide. Positions that matter are measured up from the
 * bottom of the terminal area, just above the extra keys. The tallest height seen is used, so the
 * scene stays where it is when the soft keyboard opens. The pixel world instead moves its ground up
 * with the keyboard, see {@link #standOn}, so that the adventurer is still there while typing.
 *
 * The artwork is dimmed while there is text on top of it, see {@link #setDim}.
 */
public final class FeentyBackdrop extends Drawable implements Runnable {

    /** Roughly how many art pixels of the pixel world fit across a phone held upright. */
    private static final int PIXELS_ACROSS = 155;
    private static final long FRAME_MILLIS = 1000 / PixelWorld.FRAMES_PER_SECOND;

    private final FeentyStyle mStyle;
    private Bitmap mBitmap;
    private int mWidth, mHeight;
    private float mDim;

    private PixelWorld mWorld;
    private int[] mPixels;
    /** Screen pixels along one side of an art pixel. */
    private int mPixelSize;
    private final Paint mSharp = new Paint();
    private long mFrame = 2 * PixelWorld.FRAMES_PER_SECOND, mNextFrame;
    private boolean mMoving = true;
    /** The art row the adventurer's path runs along. */
    private int mGround;
    private View mFloor;
    private final int[] mFloorAt = new int[2];
    private final View.OnLayoutChangeListener mFloorMoved =
        (view, left, top, right, bottom, oldLeft, oldTop, oldRight, oldBottom) -> invalidateSelf();

    public FeentyBackdrop(FeentyStyle style) {
        mStyle = style;
        // Scaled up with hard edges
        mSharp.setFilterBitmap(false);
    }

    public FeentyStyle getStyle() {
        return mStyle;
    }

    /**
     * Whether the pixel world may move. Call again each time the window comes back into view, which
     * also gets the frames going again.
     */
    public void setMoving(boolean moving) {
        mMoving = moving;
        if (!moving) unscheduleSelf(this);
        invalidateSelf();
    }

    /**
     * The view whose bottom edge the pixel world stands on, which is the terminal, or null to let go
     * of it.
     */
    public void standOn(@Nullable View floor) {
        if (floor == mFloor) return;
        if (mFloor != null) mFloor.removeOnLayoutChangeListener(mFloorMoved);
        mFloor = floor;
        if (floor != null) floor.addOnLayoutChangeListener(mFloorMoved);
        invalidateSelf();
    }

    /** How far to fade the artwork into the background color, from 0 (not at all) to 1. */
    public void setDim(float dim) {
        if (Math.abs(dim - mDim) < .02f) return;
        mDim = dim;
        invalidateSelf();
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
        if (mStyle == FeentyStyle.PIXEL) {
            drawPixelWorld(canvas);
        } else {
            if (mBitmap == null) mBitmap = render(mWidth, mHeight);
            canvas.drawBitmap(mBitmap, getBounds().left, getBounds().top, null);
        }
        if (mDim > 0)
            canvas.drawColor((Math.round(mDim * 255) << 24) | (mStyle.background & 0x00FFFFFF));
    }

    private void drawPixelWorld(Canvas canvas) {
        if (mBitmap == null) createPixelWorld();
        // The soft keyboard moves the terminal, and the world with it
        int ground = pixelGround();
        if (ground != mGround) createScene(ground);

        canvas.save();
        canvas.translate(getBounds().left, getBounds().top);
        canvas.scale(mPixelSize, mPixelSize);
        canvas.drawBitmap(mBitmap, 0, 0, mSharp);
        canvas.restore();

        // Each drawn frame asks for the next, so the world stands still while nobody can see it
        if (!mMoving) return;
        long now = SystemClock.uptimeMillis();
        if (mNextFrame <= now) mNextFrame = now + FRAME_MILLIS;
        unscheduleSelf(this);
        scheduleSelf(this, mNextFrame);
    }

    private void createPixelWorld() {
        // Room taken by the extra keys and navigation bar
        float bottomPx = mHeight - 112 * Resources.getSystem().getDisplayMetrics().density;
        mPixelSize = Math.max(2, Math.round(Math.min(mWidth, bottomPx * .8f) / PIXELS_ACROSS));
        int width = (mWidth + mPixelSize - 1) / mPixelSize;
        int height = (mHeight + mPixelSize - 1) / mPixelSize;
        mPixels = new int[width * height];
        mBitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
        createScene(pixelGround());
    }

    private void createScene(int ground) {
        mGround = ground;
        mWorld = new PixelWorld(mBitmap.getWidth(), mBitmap.getHeight(), ground);
        renderFrame();
    }

    /** Just above the bottom of the terminal. */
    private int pixelGround() {
        // Until the terminal has been laid out, allow for the extra keys and navigation bar
        float floor = mHeight - 123 * Resources.getSystem().getDisplayMetrics().density;
        if (mFloor != null && mFloor.getHeight() > 0) {
            mFloor.getLocationInWindow(mFloorAt);
            floor = mFloorAt[1] + mFloor.getHeight();
        }
        return Math.max(40, Math.round(floor / mPixelSize) - 15);
    }

    private void renderFrame() {
        mWorld.draw(mPixels, mFrame);
        int width = mBitmap.getWidth();
        mBitmap.setPixels(mPixels, 0, width, 0, 0, width, mBitmap.getHeight());
    }

    /** The next frame of the pixel world. */
    @Override
    public void run() {
        if (!mMoving || mBitmap == null) return;
        mFrame++;
        renderFrame();
        invalidateSelf();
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
            case QUEST:
                quest(canvas, w, h, bottom);
                break;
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

    /** A moonlit kingdom: stars, a full moon, mountains, a lit castle, pine forest and fireflies. */
    private void quest(Canvas canvas, float w, float h, float bottom) {
        fill(canvas, w, h, vertical(0, bottom,
            new int[]{0xFF090D26, 0xFF141C44, 0xFF2B3568, 0xFF4B4F86}, new float[]{0f, .45f, .72f, .88f}));
        // Positions across the sky were laid out on a screen 540 wide
        float wide = w / 540f;

        Paint paint = paint();
        long[] seed = {11};
        for (int i = 0; i < 150 * wide; i++) {
            float x = next(seed) * w;
            float y = next(seed) * bottom * .62f;
            float radius = .4f + next(seed) * .9f;
            paint.setColor(((int) ((.12f + next(seed) * .45f) * 255) << 24) | 0x00FFF6DE);
            canvas.drawCircle(x, y, radius, paint);
        }
        paint.setColor(0xBFFFF0C8);
        for (int i = 0; i < 9; i++) {
            float x = 30 + next(seed) * (w - 60);
            float y = 30 + next(seed) * 520;
            sparkle(canvas, paint, x, y, 3 + next(seed) * 4);
        }

        float moonX = 398 * wide, moonY = bottom - 436;
        fill(canvas, w, h, new RadialGradient(moonX, moonY, 270,
            new int[]{0x57F6E8BE, 0x57F6E8BE, 0x00F6E8BE}, new float[]{0f, 60 / 270f, 1f}, Shader.TileMode.CLAMP));
        Paint moon = paint();
        moon.setShader(new RadialGradient(moonX - 26, moonY - 28, 122,
            new int[]{0xFFFFFAEA, 0xFFF3E5BD, 0xFFD9C08A}, new float[]{0f, .65f, 1f}, Shader.TileMode.CLAMP));
        canvas.drawCircle(moonX, moonY, 88, moon);
        paint.setColor(0x38BEA46E);
        float[][] craters = {{-28, -20, 17}, {22, 14, 22}, {-8, 40, 10}, {38, -34, 9}, {-46, 22, 7}};
        for (float[] crater : craters)
            canvas.drawCircle(moonX + crater[0], moonY + crater[1], crater[2], paint);

        Paint cloud = paint();
        cloud.setColor(0x8C6068A0);
        cloud.setMaskFilter(new BlurMaskFilter(7, BlurMaskFilter.Blur.NORMAL));
        float[][] clouds = {{330, 44, 110, 11}, {470, 66, 90, 9}, {90, 130, 130, 12}, {240, -150, 80, 6}};
        for (float[] c : clouds) {
            float x = c[0] * wide, y = moonY + c[1];
            canvas.drawOval(new RectF(x - c[2], y - c[3], x + c[2], y + c[3]), cloud);
        }

        Path mountains = new Path();
        mountains.moveTo(0, h);
        float[][] peaks = {{0, 250}, {70, 316}, {125, 262}, {200, 338}, {285, 236}, {360, 286}, {430, 232},
            {500, 300}, {540, 270}};
        for (float[] peak : peaks) mountains.lineTo(peak[0] * wide, bottom - peak[1]);
        mountains.lineTo(w, h);
        mountains.close();
        paint.setShader(vertical(bottom - 338, bottom, new int[]{0xFF3A4380, 0xFF222A57}, null));
        canvas.drawPath(mountains, paint);
        paint.setShader(null);

        castle(canvas, bottom);

        forest(canvas, w, h, bottom - 132, 30, 15, 0xFF182050, 3);
        forest(canvas, w, h, bottom - 84, 40, 19, 0xFF111839, 8);
        forest(canvas, w, h, bottom - 30, 50, 25, 0xFF090E24, 21);

        Paint firefly = paint();
        firefly.setShadowLayer(10, 0, 0, 0xFFFFD27A);
        long[] flies = {5};
        for (int i = 0; i < 26 * wide; i++) {
            float x = next(flies) * w;
            float y = bottom - 20 - next(flies) * 190;
            float radius = .9f + next(flies) * 1.3f;
            firefly.setColor(((int) ((.35f + next(flies) * .6f) * 255) << 24) | 0x00FFDC8C);
            canvas.drawCircle(x, y, radius, firefly);
        }
    }

    /** A four pointed star. */
    private static void sparkle(Canvas canvas, Paint paint, float x, float y, float r) {
        Path path = new Path();
        path.moveTo(x, y - r);
        path.quadTo(x, y, x + r, y);
        path.quadTo(x, y, x, y + r);
        path.quadTo(x, y, x - r, y);
        path.quadTo(x, y, x, y - r);
        canvas.drawPath(path, paint);
    }

    private static void triangle(Canvas canvas, Paint paint, float x1, float y1, float x2, float y2,
                                 float x3, float y3) {
        Path path = new Path();
        path.moveTo(x1, y1);
        path.lineTo(x2, y2);
        path.lineTo(x3, y3);
        path.close();
        canvas.drawPath(path, paint);
    }

    /** The castle on its rock, at the left. */
    private static void castle(Canvas canvas, float bottom) {
        Paint stone = paint();
        stone.setColor(0xFF141A3C);
        Path rock = new Path();
        rock.moveTo(40, bottom - 90);
        rock.lineTo(74, bottom - 190);
        rock.lineTo(96, bottom - 222);
        rock.lineTo(212, bottom - 226);
        rock.lineTo(240, bottom - 180);
        rock.lineTo(288, bottom - 90);
        rock.close();
        canvas.drawPath(rock, stone);

        Paint roof = paint();
        roof.setColor(0xFF1D2450);
        Paint flag = paint();
        flag.setColor(0xFFE8C36A);
        // Left edge, width, height of the wall top, height of the roof
        float[][] towers = {{100, 22, 292, 34}, {128, 34, 330, 48}, {172, 20, 306, 36}, {196, 18, 272, 28}};
        for (float[] tower : towers) {
            float x = tower[0], width = tower[1], top = bottom - tower[2], tip = top - tower[3];
            float middle = x + width / 2;
            canvas.drawRect(x, top, x + width, bottom - 214, stone);
            triangle(canvas, roof, x - 5, top, middle, tip, x + width + 5, top);
            canvas.drawRect(middle - .6f, tip - 9, middle + .6f, tip, flag);
            triangle(canvas, flag, middle, tip - 9, middle + 11, tip - 6, middle, tip - 3);
        }

        canvas.drawRect(98, bottom - 256, 216, bottom - 214, stone);
        for (float x = 98; x < 214; x += 14)
            canvas.drawRect(x, bottom - 263, x + 8, bottom - 255, stone);

        Paint window = paint();
        window.setColor(0xFFFFC978);
        window.setShadowLayer(9, 0, 0, 0xFFFFB35C);
        float[][] windows = {{109, 276}, {141, 308}, {150, 308}, {145, 284}, {180, 290}, {203, 258}, {119, 240},
            {164, 240}, {190, 242}};
        for (float[] at : windows) {
            float y = bottom - at[1];
            canvas.drawRoundRect(new RectF(at[0], y, at[0] + 4.5f, y + 9), 2.2f, 2.2f, window);
        }
    }

    /** A row of pine trees. */
    private static void forest(Canvas canvas, float w, float h, float base, float height, float step,
                               int color, long start) {
        long[] seed = {start};
        Path path = new Path();
        path.moveTo(0, h);
        path.lineTo(0, base);
        for (float x = -10; x < w + 20; x += step) {
            float tree = height * (.6f + next(seed) * .7f);
            float ground = (float) (base + Math.sin(x * .018 + start) * 14);
            path.lineTo(x, ground);
            path.lineTo(x + step * .5f, ground - tree);
            path.lineTo(x + step, ground);
        }
        path.lineTo(w, h);
        path.close();
        Paint paint = paint();
        paint.setColor(color);
        canvas.drawPath(path, paint);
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
