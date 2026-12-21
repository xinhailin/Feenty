package com.termux.shared.termux.extrakeys;

import android.content.res.Resources;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.InsetDrawable;

import com.google.android.material.button.MaterialButton;
import com.termux.shared.theme.FeentyPalette;

/** Feenty neon look for the extra keys: each key group has its own glowing accent color. */
final class NeonKeyStyle {

    /** Normal state, finger on the key, and a toggled on CTRL/ALT/SHIFT/FN. */
    enum State { IDLE, PRESSED, ACTIVE }

    private NeonKeyStyle() {}

    static int accentFor(String key) {
        if (key == null) return FeentyPalette.GREEN;
        switch (key) {
            case "UP":
            case "DOWN":
            case "LEFT":
            case "RIGHT":
                return FeentyPalette.CYAN;
            case "CTRL":
            case "ALT":
            case "SHIFT":
            case "FN":
                return FeentyPalette.MAGENTA;
            case "ESC":
                return FeentyPalette.PINK;
            case "TAB":
                return FeentyPalette.YELLOW;
            case "HOME":
            case "END":
            case "PGUP":
            case "PGDN":
                return FeentyPalette.PURPLE;
            default:
                return FeentyPalette.GREEN;
        }
    }

    static void apply(MaterialButton button, String key, State state) {
        int accent = accentFor(key);
        float density = Resources.getSystem().getDisplayMetrics().density;

        GradientDrawable shape = new GradientDrawable();
        shape.setCornerRadius(7 * density);
        shape.setStroke(Math.max(1, Math.round(density)), withAlpha(accent, state == State.IDLE ? 0x99 : 0xFF));
        shape.setColor(state == State.ACTIVE ? accent : withAlpha(accent, state == State.PRESSED ? 0x66 : 0x1F));

        int gap = Math.round(2 * density);
        Drawable background = new InsetDrawable(shape, gap);
        button.setBackground(background);
        // The Material text button style tints backgrounds transparent, which would hide ours
        button.setBackgroundTintList(null);
        button.setPadding(0, 0, 0, 0);

        int textColor = state == State.ACTIVE ? FeentyPalette.BACKGROUND
            : state == State.PRESSED ? 0xFFFFFFFF : accent;
        button.setTextColor(textColor);
        button.setShadowLayer(state == State.ACTIVE ? 0 : 6 * density, 0, 0, accent);
    }

    private static int withAlpha(int color, int alpha) {
        return (color & 0x00FFFFFF) | (alpha << 24);
    }

}
