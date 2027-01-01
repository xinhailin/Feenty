package com.termux.shared.theme;

import com.termux.shared.termux.TermuxConstants;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Properties;

/**
 * The Feenty looks. The user switches between them with "fdx visual", which writes the name
 * to ~/.termux/feenty-style and asks the app to reload.
 *
 * The prompt and welcome message use the same accent colors, see assets/feenty/shell.sh and motd.sh.
 */
public enum FeentyStyle {

    /** A moonlit kingdom, gold framed keys and a direction pad. The game look, and the default. */
    QUEST("quest",
        0xFF111838, 0xFF121836, 0xFF080C1F,
        0xFF1C2449, 0xFF2C2652, 0xFF453C72, 0xFF4A3A20, 0xFF2C3566,
        0xFFA2A8CF, 0xFFF0CA74,
        "#f5efdd", "#232c55", "#5b7ad9", "#c3cfff", "#e8c36a", "#f6dc93"),

    /** A sunset over mountain ridges. */
    DUSK("dusk",
        0xFF181A34, 0xFF17182C, 0xFF10111E,
        0xFF1E1E32, 0xFF2E2740, 0xFF443A5A, 0xFF3A2C33, 0xFF2C2A44,
        0xFFA3A3C0, 0xFFF2B48C,
        "#e8eaf2", "#2a2b47", "#a9b8f0", "#c0ccf8", "#e5b877", "#f6d39a"),

    /** Fine contour lines, like a map. */
    CONTOUR("contour",
        0xFF122023, 0xFF111E21, 0xFF0C1416,
        0xFF17272A, 0xFF21352F, 0xFF30504A, 0xFF2F3424, 0xFF22363A,
        0xFF8BA3A3, 0xFFDBC08C,
        "#e6ece9", "#21363a", "#86b4cc", "#a3cde0", "#d6bd85", "#ead6a5"),

    /** Flowing ribbons of light. */
    SILK("silk",
        0xFF121830, 0xFF131733, 0xFF0D1022,
        0xFF1B2040, 0xFF242A52, 0xFF39427A, 0xFF1F3B4A, 0xFF272D55,
        0xFF939AC0, 0xFF8FE0D2,
        "#e9ebf7", "#262d55", "#9bb6ff", "#bccdff", "#e3c48a", "#f2d8a6"),

    /** A live pixel art world behind the terminal, with square pixel keys. A game look too. */
    PIXEL("pixel",
        0xFF14142E, 0xFF191935, 0xFF0D0D20,
        0xFF343A6E, 0xFF4B3A78, 0xFF232754, 0xFFFFD166, 0xFF30345F,
        0xFFA4A6C8, 0xFFFFD166,
        "#f4f1ff", "#262a52", "#5b7ad9", "#b9c8ff", "#f0c45c", "#ffdd88");

    public static final int TEXT = 0xFFE4E7F0;
    public static final int KEY_TEXT = 0xFFC6CAD8;
    public static final int ERROR = 0xFFE07A7F;

    public final String id;
    /** Terminal background color. Anything else chosen by the user hides the artwork. */
    public final int background;
    /** Drawer. */
    public final int surface;
    /** Behind the extra keys and the navigation bar. */
    public final int tray;
    public final int key, keyArrow, keyPressed, keyLocked, line;
    public final int muted, accent;

    private final String mForeground, mBlack, mBlue, mBrightBlue, mYellow, mBrightYellow;

    private static volatile FeentyStyle sCurrent = QUEST;

    FeentyStyle(String id, int background, int surface, int tray, int key, int keyArrow, int keyPressed,
                int keyLocked, int line, int muted, int accent,
                String foreground, String black, String blue, String brightBlue,
                String yellow, String brightYellow) {
        this.id = id;
        this.background = background;
        this.surface = surface;
        this.tray = tray;
        this.key = key;
        this.keyArrow = keyArrow;
        this.keyPressed = keyPressed;
        this.keyLocked = keyLocked;
        this.line = line;
        this.muted = muted;
        this.accent = accent;
        mForeground = foreground;
        mBlack = black;
        mBlue = blue;
        mBrightBlue = brightBlue;
        mYellow = yellow;
        mBrightYellow = brightYellow;
    }

    /** The colors this style changes in the terminal palette, in colors.properties form. */
    public Properties terminalColors() {
        Properties colors = new Properties();
        colors.setProperty("background", hex(background));
        colors.setProperty("foreground", mForeground);
        colors.setProperty("cursor", hex(accent));
        colors.setProperty("color0", mBlack);
        colors.setProperty("color3", mYellow);
        colors.setProperty("color11", mBrightYellow);
        colors.setProperty("color8", hex(muted));
        colors.setProperty("color4", mBlue);
        colors.setProperty("color12", mBrightBlue);
        return colors;
    }

    private static String hex(int color) {
        return String.format("#%06x", color & 0xFFFFFF);
    }

    public static FeentyStyle current() {
        return sCurrent;
    }

    /** Read the style the user chose. Missing or unknown means {@link #QUEST}. */
    public static FeentyStyle reload() {
        FeentyStyle chosen = QUEST;
        File file = new File(TermuxConstants.TERMUX_DATA_HOME_DIR_PATH, "feenty-style");
        if (file.isFile()) {
            try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(new FileInputStream(file), StandardCharsets.UTF_8))) {
                String name = reader.readLine();
                for (FeentyStyle style : values())
                    if (name != null && style.id.equals(name.trim())) chosen = style;
            } catch (IOException e) {
                // Keep the default, the look is not worth failing over
            }
        }
        sCurrent = chosen;
        return chosen;
    }

}
