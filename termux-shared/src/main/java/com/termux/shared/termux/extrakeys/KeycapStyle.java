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
import com.termux.shared.theme.FeentyStyle;

/**
 * Feenty look for the extra keys: rounded keys in the colors of the current style, with the arrows
 * picked out in its accent. A locked CTRL, ALT, SHIFT or FN lights a small indicator, like a caps
 * lock light.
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
        FeentyStyle style = FeentyStyle.current();
        boolean arrow = isArrow(key);

        int face = state == State.PRESSED ? style.keyPressed
            : state == State.ACTIVE ? style.keyLocked
            : arrow ? style.keyArrow : style.key;
        // A faint outline, in the accent color for the arrows and locked keys
        int border = arrow || state == State.ACTIVE ? (style.accent & 0x00FFFFFF) | 0x4D000000 : 0x12FFFFFF;
        button.setBackground(new Keycap(face, border, style.accent, state));
        // The Material text button style tints backgrounds transparent, which would hide ours
        button.setBackgroundTintList(null);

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

    private static final class Keycap extends Drawable {

        private final float mDensity = Resources.getSystem().getDisplayMetrics().density;
        private final Paint mPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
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
