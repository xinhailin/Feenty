package com.termux.app.feenty;

import android.content.res.ColorStateList;
import android.content.res.Resources;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.InsetDrawable;
import android.graphics.drawable.LayerDrawable;
import android.graphics.drawable.RippleDrawable;
import android.graphics.drawable.StateListDrawable;
import android.provider.Settings;
import android.view.View;
import android.view.Window;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.termux.R;
import com.termux.app.TermuxActivity;
import com.termux.terminal.TerminalEmulator;
import com.termux.terminal.TerminalSession;
import com.termux.shared.theme.FeentyStyle;

/** Colors the parts of the terminal screen around the text to match the current style. */
public final class FeentyChrome {

    private FeentyChrome() {}

    public static void apply(TermuxActivity activity) {
        FeentyStyle style = FeentyStyle.current();

        Window window = activity.getWindow();
        Drawable background = window.getDecorView().getBackground();
        if (!(background instanceof FeentyBackdrop) || ((FeentyBackdrop) background).getStyle() != style) {
            if (background instanceof FeentyBackdrop) ((FeentyBackdrop) background).standOn(null);
            background = new FeentyBackdrop(style);
            window.getDecorView().setBackground(background);
        }
        ((FeentyBackdrop) background).standOn(activity.findViewById(R.id.terminal_view));
        // The pixel world keeps still when animations are turned off for the whole device
        ((FeentyBackdrop) background).setMoving(Settings.Global.getFloat(activity.getContentResolver(),
            Settings.Global.ANIMATOR_DURATION_SCALE, 1) != 0);
        // The sky of the artwork continues behind the status bar
        window.setStatusBarColor(Color.TRANSPARENT);
        window.setNavigationBarColor(style.tray);

        // The strip behind the navigation bar and the spacer under the keys match the key tray
        View root = activity.findViewById(R.id.activity_termux_root_view);
        if (root != null) root.setBackground(new BottomStrip(root, style.tray));
        View spacer = activity.findViewById(R.id.activity_termux_bottom_space_view);
        if (spacer != null) spacer.setBackgroundColor(style.tray);

        View toolbar = activity.findViewById(R.id.terminal_toolbar_view_pager);
        if (toolbar != null) toolbar.setBackgroundColor(style.tray);

        View drawer = activity.findViewById(R.id.left_drawer);
        if (drawer != null) {
            // A one dp line along the right edge
            LayerDrawable surface = new LayerDrawable(new Drawable[]{
                new ColorDrawable(style.line), new ColorDrawable(style.surface)});
            surface.setLayerInset(1, 0, 0, Math.round(dp(1)), 0);
            drawer.setBackground(surface);
        }

        ImageButton settings = activity.findViewById(R.id.settings_button);
        if (settings != null) settings.setImageTintList(ColorStateList.valueOf(style.accent));
        TextView newSession = activity.findViewById(R.id.new_session_button);
        if (newSession != null) newSession.setTextColor(style.accent);
    }

    /**
     * Fade the artwork as text fills the screen, so that the text stays easy to read. A cleared
     * screen shows the whole scene again.
     */
    public static void dimForText(TermuxActivity activity) {
        Drawable background = activity.getWindow().getDecorView().getBackground();
        if (!(background instanceof FeentyBackdrop)) return;

        TerminalSession session = activity.getCurrentSession();
        TerminalEmulator emulator = session == null ? null : session.getEmulator();
        float filled = 0;
        if (emulator != null && emulator.mRows > 0)
            // A full screen program uses all of it
            filled = emulator.isAlternateBufferActive() ? 1 : (emulator.getCursorRow() + 1f) / emulator.mRows;
        ((FeentyBackdrop) background).setDim(Math.max(0, Math.min(1, (filled - .35f) / .3f)) * .7f);
    }

    /** Row in the session list: the current session is filled, with an accent bar. */
    public static Drawable sessionBackground() {
        FeentyStyle style = FeentyStyle.current();

        GradientDrawable bar = rounded(style.accent);
        GradientDrawable fill = rounded(style.keyArrow);
        LayerDrawable current = new LayerDrawable(new Drawable[]{bar, fill});
        current.setLayerInset(0, Math.round(dp(8)), Math.round(dp(2)), Math.round(dp(8)), Math.round(dp(2)));
        current.setLayerInset(1, Math.round(dp(11)), Math.round(dp(2)), Math.round(dp(8)), Math.round(dp(2)));

        StateListDrawable states = new StateListDrawable();
        states.addState(new int[]{android.R.attr.state_activated}, current);
        states.addState(new int[]{}, new RippleDrawable(ColorStateList.valueOf(style.keyPressed), null,
            new ColorDrawable(Color.WHITE)));
        return states;
    }

    /** Field on the second page of the toolbar, for typing a whole line. */
    public static void styleTextInput(View input) {
        FeentyStyle style = FeentyStyle.current();
        GradientDrawable field = rounded(style.key);
        field.setStroke(Math.round(dp(1)), style.line);
        input.setBackground(new InsetDrawable(field, Math.round(dp(3))));
        input.setPadding(Math.round(dp(13)), 0, Math.round(dp(13)), 0);
    }

    /** Paints the bottom padding of a view, leaving the rest clear. */
    private static final class BottomStrip extends Drawable {

        private final View mView;
        private final Paint mPaint = new Paint();

        BottomStrip(View view, int color) {
            mView = view;
            mPaint.setColor(color);
        }

        @Override
        public void draw(@NonNull Canvas canvas) {
            Rect bounds = getBounds();
            canvas.drawRect(bounds.left, bounds.bottom - mView.getPaddingBottom(), bounds.right, bounds.bottom, mPaint);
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

    private static GradientDrawable rounded(int color) {
        GradientDrawable shape = new GradientDrawable();
        shape.setColor(color);
        shape.setCornerRadius(dp(8));
        return shape;
    }

    private static float dp(float value) {
        return value * Resources.getSystem().getDisplayMetrics().density;
    }

}
