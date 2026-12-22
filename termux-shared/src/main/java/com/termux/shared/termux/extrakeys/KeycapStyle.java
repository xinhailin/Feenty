package com.termux.shared.termux.extrakeys;

import android.content.res.Resources;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.util.TypedValue;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.android.material.button.MaterialButton;
import com.termux.shared.theme.FeentyPalette;

/**
 * Feenty look for the extra keys: keycaps like a physical keyboard. A locked CTRL, ALT, SHIFT or FN
 * lights a small indicator, like a caps lock light.
 */
final class KeycapStyle {

    /** Normal state, finger on the key, and a toggled on CTRL/ALT/SHIFT/FN. */
    enum State { IDLE, PRESSED, ACTIVE }

    private KeycapStyle() {}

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
        button.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        button.setLetterSpacing(0);
        button.setTextSize(TypedValue.COMPLEX_UNIT_SP, isArrow ? 18 : 13);
        button.setPadding(0, 0, 0, 0);
    }

    static void apply(MaterialButton button, String key, State state) {
        button.setBackground(new Keycap(faceColor(key, state), state));
        // The Material text button style tints backgrounds transparent, which would hide ours
        button.setBackgroundTintList(null);
        if (state == State.ACTIVE)
            button.setTextColor(FeentyPalette.ACCENT);
        else
            button.setTextColor(isNamedKey(key) && state == State.IDLE ? FeentyPalette.MUTED : FeentyPalette.TEXT);
    }

    private static int faceColor(String key, State state) {
        if (state == State.PRESSED) return FeentyPalette.KEY_PRESSED;
        if (state == State.ACTIVE) return FeentyPalette.KEY_LOCKED;
        // The arrows are lighter so they read as one cluster
        return isArrow(key) ? FeentyPalette.KEY_STRONG : FeentyPalette.KEY;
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

    private static final class Keycap extends Drawable {

        private final float mDensity = Resources.getSystem().getDisplayMetrics().density;
        private final Paint mPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final int mFaceColor;
        private final State mState;

        Keycap(int faceColor, State state) {
            mFaceColor = faceColor;
            mState = state;
        }

        @Override
        public void draw(@NonNull Canvas canvas) {
            Rect bounds = getBounds();
            float gap = 2 * mDensity;
            float radius = 6 * mDensity;

            RectF edge = new RectF(bounds.left + gap, bounds.top + gap, bounds.right - gap, bounds.bottom - gap);
            mPaint.setColor(FeentyPalette.KEY_EDGE);
            canvas.drawRoundRect(edge, radius, radius, mPaint);

            // A pressed key sinks towards its bottom edge
            boolean pressed = mState == State.PRESSED;
            RectF face = new RectF(edge.left, edge.top + (pressed ? mDensity : 0),
                edge.right, edge.bottom - (pressed ? 0.5f : 2) * mDensity);
            mPaint.setColor(mFaceColor);
            canvas.drawRoundRect(face, radius, radius, mPaint);

            if (mState == State.ACTIVE) {
                float half = face.width() * 0.18f;
                mPaint.setColor(FeentyPalette.ACCENT);
                canvas.drawRoundRect(new RectF(face.centerX() - half, face.bottom - 4.5f * mDensity,
                    face.centerX() + half, face.bottom - 2.5f * mDensity), mDensity, mDensity, mPaint);
            }
        }

        @Override
        public void setAlpha(int alpha) {}

        @Override
        public void setColorFilter(@Nullable ColorFilter colorFilter) {}

        @Override
        public int getOpacity() {
            return PixelFormat.TRANSLUCENT;
        }

    }

}
