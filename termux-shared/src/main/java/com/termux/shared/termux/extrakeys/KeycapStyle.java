package com.termux.shared.termux.extrakeys;

import android.content.Context;
import android.content.res.Resources;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorFilter;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.RadialGradient;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.util.TypedValue;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.android.material.button.MaterialButton;
import com.termux.shared.R;
import com.termux.shared.theme.FeentyStyle;

/**
 * Feenty look for the extra keys.
 *
 * The Quest style frames every key in gold and joins neighbouring arrow keys into one direction
 * pad. The Pixel style draws square keys in pixel art with a pixel font. The other styles use flat
 * rounded keys with the arrows picked out in the accent color. A locked CTRL, ALT, SHIFT or FN
 * stands out in all of them.
 */
final class KeycapStyle {

    /** Normal state, finger on the key, and a toggled on CTRL/ALT/SHIFT/FN. */
    enum State { IDLE, PRESSED, ACTIVE }

    /** Sides of an arrow key that continue into another arrow key. */
    private static final int JOIN_LEFT = 1, JOIN_UP = 2, JOIN_RIGHT = 4, JOIN_DOWN = 8;
    /** The key is in the upper or lower row of a direction pad two rows high. */
    private static final int PAD_UPPER = 16, PAD_LOWER = 32;

    private static final String QUEST_FONT = "feenty/JetBrainsMonoNL-Regular.ttf";
    private static final String PIXEL_FONT = "feenty/Silkscreen-Regular.ttf";
    private static Typeface sQuestFont, sPixelFont;

    private KeycapStyle() {}

    /** Remember how a key sits next to other arrow keys. Call before {@link #apply}. */
    static void applyPlace(MaterialButton button, ExtraKeyButton[][] keys, int row, int col) {
        button.setTag(R.id.feenty_key_joins, joins(keys, row, col));
    }

    private static int joins(ExtraKeyButton[][] keys, int row, int col) {
        if (!isArrowAt(keys, row, col)) return 0;
        int joins = 0;
        if (isArrowAt(keys, row, col - 1)) joins |= JOIN_LEFT;
        if (isArrowAt(keys, row, col + 1)) joins |= JOIN_RIGHT;
        if (isArrowAt(keys, row - 1, col)) joins |= JOIN_UP;
        if (isArrowAt(keys, row + 1, col)) joins |= JOIN_DOWN;
        for (int c = 0; c < keys[row].length; c++) {
            if (!isArrowAt(keys, row, c)) continue;
            if (isArrowAt(keys, row - 1, c)) joins |= PAD_LOWER;
            if (isArrowAt(keys, row + 1, c)) joins |= PAD_UPPER;
        }
        return joins;
    }

    private static boolean isArrowAt(ExtraKeyButton[][] keys, int row, int col) {
        return row >= 0 && row < keys.length && col >= 0 && col < keys[row].length
            && isArrow(keys[row][col].getKey());
    }

    /** Set the legend once, when the key is created. */
    static void applyLegend(MaterialButton button, ExtraKeyButton info) {
        boolean isArrow = isArrow(info.getKey());
        // Named keys are lower case like on a keyboard. Custom labels are left as the user wrote them.
        boolean hasDefaultLegend = info.getDisplay().equals(info.getKey())
            || ("TAB".equals(info.getKey()) && "\u21B9".equals(info.getDisplay()));
        if (hasDefaultLegend && isNamedKey(info.getKey())) {
            button.setAllCaps(false);
            button.setText(info.getKey().toLowerCase(java.util.Locale.ROOT));
        }
        FeentyStyle style = FeentyStyle.current();
        if (style == FeentyStyle.QUEST)
            button.setTypeface(questFont(button.getContext()), Typeface.BOLD);
        else if (style == FeentyStyle.PIXEL)
            button.setTypeface(pixelFont(button.getContext()), Typeface.NORMAL);
        else
            button.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        button.setLetterSpacing(0);
        button.setTextSize(TypedValue.COMPLEX_UNIT_SP, isArrow ? 18 : style == FeentyStyle.PIXEL ? 12 : 13);
        button.setPadding(0, 0, 0, 0);
    }

    private static Typeface pixelFont(Context context) {
        if (sPixelFont == null) {
            try {
                sPixelFont = Typeface.createFromAsset(context.getAssets(), PIXEL_FONT);
            } catch (RuntimeException e) {
                sPixelFont = Typeface.MONOSPACE;
            }
        }
        return sPixelFont;
    }

    private static Typeface questFont(Context context) {
        if (sQuestFont == null) {
            try {
                sQuestFont = Typeface.createFromAsset(context.getAssets(), QUEST_FONT);
            } catch (RuntimeException e) {
                sQuestFont = Typeface.MONOSPACE;
            }
        }
        return sQuestFont;
    }

    static void apply(MaterialButton button, String key, State state) {
        FeentyStyle style = FeentyStyle.current();
        boolean arrow = isArrow(key);

        // The Material text button style tints backgrounds transparent, which would hide ours
        button.setBackgroundTintList(null);

        if (style == FeentyStyle.QUEST) {
            Object joins = button.getTag(R.id.feenty_key_joins);
            button.setBackground(arrow
                ? new PadSegment(key, joins instanceof Integer ? (Integer) joins : 0, state)
                : new GoldKey(state));
            // The direction pad draws its own arrows, the text stays for screen readers
            button.setTextColor(arrow ? Color.TRANSPARENT : state == State.ACTIVE ? 0xFFFFE3A0 : 0xFFF3EAD2);
            return;
        }

        if (style == FeentyStyle.PIXEL) {
            PixelKey pixels = new PixelKey(arrow ? key : null, state);
            button.setBackground(pixels);
            // The legend stands on the face of the key, above its shaded edge, and moves with it
            int unit = pixels.mUnit, sink = state == State.PRESSED ? unit : 0;
            button.setPadding(0, sink, 0, 2 * unit - sink);
            button.setTextColor(arrow ? Color.TRANSPARENT : state == State.ACTIVE ? 0xFF1A1533 : 0xFFFFF1D6);
            return;
        }

        int face = state == State.PRESSED ? style.keyPressed
            : state == State.ACTIVE ? style.keyLocked
            : arrow ? style.keyArrow : style.key;
        // A faint outline, in the accent color for the arrows and locked keys
        int border = arrow || state == State.ACTIVE ? (style.accent & 0x00FFFFFF) | 0x4D000000 : 0x12FFFFFF;
        button.setBackground(new Keycap(face, border, style.accent, state));

        if (arrow || state == State.ACTIVE)
            button.setTextColor(style.accent);
        else
            button.setTextColor(isNamedKey(key) && state == State.IDLE ? FeentyStyle.KEY_TEXT : FeentyStyle.TEXT);
    }

    private static boolean isArrow(String key) {
        return "UP".equals(key) || "DOWN".equals(key) || "LEFT".equals(key) || "RIGHT".equals(key);
    }

    private static boolean isNamedKey(String key) {
        if (key == null) return false;
        switch (key) {
            case "ESC":
            case "TAB":
            case "CTRL":
            case "ALT":
            case "SHIFT":
            case "FN":
            case "HOME":
            case "END":
            case "PGUP":
            case "PGDN":
                return true;
            default:
                return false;
        }
    }

    private abstract static class KeyDrawable extends Drawable {

        final float mDensity = Resources.getSystem().getDisplayMetrics().density;
        final Paint mPaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.DITHER_FLAG);

        @Override
        public void setAlpha(int alpha) {}

        @Override
        public void setColorFilter(@Nullable ColorFilter colorFilter) {}

        @Override
        public int getOpacity() {
            return PixelFormat.TRANSLUCENT;
        }

        /** Fill or stroke with a top to bottom gradient from here on. */
        void gradient(float top, float bottom, int... colors) {
            // The paint's own alpha would fade the gradient
            mPaint.setColor(0xFF000000);
            mPaint.setShader(new LinearGradient(0, top, 0, bottom, colors, null, Shader.TileMode.CLAMP));
        }

        void gold(float top, float bottom) {
            gradient(top, bottom, 0xFFF6DC93, 0xFFB98F3C, 0xFF7D5D22);
        }

        void solid(int color) {
            mPaint.setShader(null);
            mPaint.setColor(color);
        }

    }

    /** Quest: a navy key in a gold frame, with a small diamond on top. */
    private static final class GoldKey extends KeyDrawable {

        private final State mState;

        GoldKey(State state) {
            mState = state;
        }

        @Override
        public void draw(@NonNull Canvas canvas) {
            Rect bounds = getBounds();
            float d = mDensity;
            float gap = 2.4f * d, radius = 7 * d;
            float sink = mState == State.PRESSED ? d : 0;
            RectF face = new RectF(bounds.left + gap, bounds.top + gap + sink,
                bounds.right - gap, bounds.bottom - gap + sink);

            mPaint.setStyle(Paint.Style.FILL);
            if (mState == State.PRESSED) gradient(face.top, face.bottom, 0xFF4F4586, 0xFF2C2652);
            else if (mState == State.ACTIVE) gradient(face.top, face.bottom, 0xFF5E4A22, 0xFF2E2411);
            else gradient(face.top, face.bottom, 0xFF28335F, 0xFF141A39);
            canvas.drawRoundRect(face, radius, radius, mPaint);

            mPaint.setStyle(Paint.Style.STROKE);
            mPaint.setStrokeWidth(1.3f * d);
            gold(face.top, face.bottom);
            RectF frame = new RectF(face);
            frame.inset(.65f * d, .65f * d);
            canvas.drawRoundRect(frame, radius, radius, mPaint);

            mPaint.setStrokeWidth(.8f * d);
            solid(0x30F6DC93);
            RectF inner = new RectF(face);
            inner.inset(3 * d, 3 * d);
            canvas.drawRoundRect(inner, radius - 2.5f * d, radius - 2.5f * d, mPaint);

            mPaint.setStyle(Paint.Style.FILL);
            solid(0xFFF0D085);
            Path diamond = new Path();
            float x = face.centerX(), y = frame.top;
            diamond.moveTo(x, y - 2.6f * d);
            diamond.lineTo(x + 3.2f * d, y);
            diamond.lineTo(x, y + 2.6f * d);
            diamond.lineTo(x - 3.2f * d, y);
            diamond.close();
            canvas.drawPath(diamond, mPaint);

            if (mState == State.ACTIVE) {
                float half = face.width() * .18f;
                solid(0xFFFFD97A);
                canvas.drawRoundRect(new RectF(x - half, face.bottom - 6 * d, x + half, face.bottom - 4 * d),
                    d, d, mPaint);
            }
        }

    }

    /** Quest: one arrow of the direction pad. Joined sides run into the next key without a frame. */
    private static final class PadSegment extends KeyDrawable {

        private final String mKey;
        private final int mJoins;
        private final State mState;

        PadSegment(String key, int joins, State state) {
            mKey = key;
            mJoins = joins;
            mState = state;
        }

        @Override
        public void draw(@NonNull Canvas canvas) {
            Rect bounds = getBounds();
            float d = mDensity;
            float gap = 2.4f * d, radius = 8 * d;
            // The gradients run over both rows of the pad
            float top = (mJoins & PAD_LOWER) != 0 ? bounds.top - bounds.height() : bounds.top;
            float bottom = (mJoins & PAD_UPPER) != 0 ? bounds.bottom + bounds.height() : bounds.bottom;

            canvas.save();
            canvas.clipRect(bounds);

            Path outline = outline(bounds, gap, radius);
            mPaint.setStyle(Paint.Style.FILL);
            if (mState == State.PRESSED) gradient(top, bottom, 0xFF7565B8, 0xFF453C72);
            else gradient(top, bottom, 0xFF3A3163, 0xFF1D1A3E);
            canvas.drawPath(outline, mPaint);

            mPaint.setStyle(Paint.Style.STROKE);
            mPaint.setStrokeWidth(1.8f * d);
            gold(top, bottom);
            canvas.drawPath(outline, mPaint);

            mPaint.setStrokeWidth(.8f * d);
            solid(0x38F6DC93);
            canvas.drawPath(outline(bounds, gap + 3 * d, radius - 2.5f * d), mPaint);

            mPaint.setStyle(Paint.Style.FILL);
            drawArrow(canvas, bounds.exactCenterX(), bounds.exactCenterY() + (mState == State.PRESSED ? d : 0));
            canvas.restore();
        }

        /** The key face, stretched past the edge on each side where another arrow key continues it. */
        private Path outline(Rect bounds, float inset, float radius) {
            RectF core = new RectF(bounds.left + inset, bounds.top + inset,
                bounds.right - inset, bounds.bottom - inset);
            Path path = new Path();
            path.addRoundRect(core, radius, radius, Path.Direction.CW);
            // Far enough that the end of an arm is outside the key
            float past = 4 * radius + 4 * mDensity;
            if ((mJoins & JOIN_UP) != 0)
                join(path, core.left, bounds.top - past, core.right, core.centerY());
            if ((mJoins & JOIN_DOWN) != 0)
                join(path, core.left, core.centerY(), core.right, bounds.bottom + past);
            if ((mJoins & JOIN_LEFT) != 0)
                join(path, bounds.left - past, core.top, core.centerX(), core.bottom);
            if ((mJoins & JOIN_RIGHT) != 0)
                join(path, core.centerX(), core.top, bounds.right + past, core.bottom);
            return path;
        }

        private static void join(Path path, float left, float top, float right, float bottom) {
            Path arm = new Path();
            arm.addRect(left, top, right, bottom, Path.Direction.CW);
            path.op(arm, Path.Op.UNION);
        }

        private void drawArrow(Canvas canvas, float x, float y) {
            float s = 6.5f * mDensity;
            mPaint.setColor(0xFF000000);
            mPaint.setShader(new RadialGradient(x, y, 2.4f * s, 0x59FFD57A, 0x00FFD57A, Shader.TileMode.CLAMP));
            canvas.drawCircle(x, y, 2.4f * s, mPaint);

            // Pointing up, then turned
            Path arrow = new Path();
            arrow.moveTo(x, y - s);
            arrow.lineTo(x + s, y + .7f * s);
            arrow.lineTo(x - s, y + .7f * s);
            arrow.close();
            canvas.save();
            if ("DOWN".equals(mKey)) canvas.rotate(180, x, y);
            else if ("LEFT".equals(mKey)) canvas.rotate(-90, x, y);
            else if ("RIGHT".equals(mKey)) canvas.rotate(90, x, y);
            solid(0xFFF8DC8E);
            canvas.drawPath(arrow, mPaint);
            canvas.restore();
        }

    }

    /** Pixel: a square key in big pixels with cut corners, lit from the top left. */
    private static final class PixelKey extends KeyDrawable {

        /** Screen pixels along one side of the key's own pixels. */
        final int mUnit = Math.max(1, Math.round(1.9f * mDensity));
        private final String mArrow;
        private final State mState;

        PixelKey(String arrow, State state) {
            mArrow = arrow;
            mState = state;
            mPaint.setAntiAlias(false);
        }

        @Override
        public void draw(@NonNull Canvas canvas) {
            Rect bounds = getBounds();
            int u = mUnit, gap = Math.round(2.3f * mDensity);
            boolean pressed = mState == State.PRESSED;
            int left = bounds.left + gap, right = bounds.right - gap;
            int top = bounds.top + gap + (pressed ? u : 0), bottom = bounds.bottom - gap;

            int face, light, shade;
            if (mState == State.ACTIVE) {
                face = 0xFFFFD166;
                light = 0xFFFFEDB0;
                shade = 0xFFC08F35;
            } else if (mArrow != null) {
                face = pressed ? 0xFF7A5FB8 : 0xFF4B3A78;
                light = pressed ? 0xFFA88BE6 : 0xFF7C64BA;
                shade = 0xFF2E2352;
            } else {
                face = pressed ? 0xFF545CA6 : 0xFF343A6E;
                light = pressed ? 0xFF8089D6 : 0xFF5C66AA;
                shade = 0xFF20244A;
            }

            // Outline, with the corner pixels left out
            rect(canvas, left + u, top, right - u, bottom, 0xFF08071A);
            rect(canvas, left, top + u, right, bottom - u, 0xFF08071A);
            rect(canvas, left + u, top + u, right - u, bottom - u, face);
            rect(canvas, left + u, top + u, right - u, top + 2 * u, light);
            rect(canvas, left + u, top + u, left + 2 * u, bottom - u, light);
            rect(canvas, right - 2 * u, top + 2 * u, right - u, bottom - u, shade);
            rect(canvas, left + 2 * u, bottom - (pressed ? 2 : 3) * u, right - u, bottom - u, shade);

            if (mArrow != null) {
                int x = bounds.centerX(), y = (top + bottom) / 2 - (pressed ? 0 : u / 2);
                arrow(canvas, x, y + u, 0xFF17102E);
                arrow(canvas, x, y, 0xFFFFD166);
            }
        }

        /** A triangle of four stacked rows, each two pixels wider than the one before. */
        private void arrow(Canvas canvas, int x, int y, int color) {
            int u = mUnit;
            boolean sideways = "LEFT".equals(mArrow) || "RIGHT".equals(mArrow);
            boolean forward = "DOWN".equals(mArrow) || "RIGHT".equals(mArrow);
            for (int row = 0; row < 4; row++) {
                // From the tip, which is on the left or on top unless the arrow points the other way
                int along = forward ? (1 - row) * u : (row - 2) * u;
                int half = row * u + u / 2;
                if (sideways) rect(canvas, x + along, y - half, x + along + u, y + half, color);
                else rect(canvas, x - half, y + along, x + half, y + along + u, color);
            }
        }

        private void rect(Canvas canvas, int left, int top, int right, int bottom, int color) {
            solid(color);
            canvas.drawRect(left, top, right, bottom, mPaint);
        }

    }

    /** A flat rounded key, used by the other styles. */
    private static final class Keycap extends KeyDrawable {

        private final int mFaceColor, mBorderColor, mAccentColor;
        private final State mState;

        Keycap(int faceColor, int borderColor, int accentColor, State state) {
            mFaceColor = faceColor;
            mBorderColor = borderColor;
            mAccentColor = accentColor;
            mState = state;
        }

        @Override
        public void draw(@NonNull Canvas canvas) {
            Rect bounds = getBounds();
            float gap = 2.3f * mDensity;
            float radius = 9 * mDensity;
            // A pressed key moves down a little
            float sink = mState == State.PRESSED ? mDensity : 0;

            RectF face = new RectF(bounds.left + gap, bounds.top + gap + sink,
                bounds.right - gap, bounds.bottom - gap + sink);
            mPaint.setStyle(Paint.Style.FILL);
            mPaint.setColor(mFaceColor);
            canvas.drawRoundRect(face, radius, radius, mPaint);

            mPaint.setStyle(Paint.Style.STROKE);
            mPaint.setStrokeWidth(mDensity);
            mPaint.setColor(mBorderColor);
            face.inset(mDensity / 2, mDensity / 2);
            canvas.drawRoundRect(face, radius, radius, mPaint);
            mPaint.setStyle(Paint.Style.FILL);

            if (mState == State.ACTIVE) {
                float half = face.width() * 0.18f;
                mPaint.setColor(mAccentColor);
                canvas.drawRoundRect(new RectF(face.centerX() - half, face.bottom - 4.5f * mDensity,
                    face.centerX() + half, face.bottom - 2.5f * mDensity), mDensity, mDensity, mPaint);
            }
        }

    }

}
