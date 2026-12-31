package com.termux.app.feenty;

import android.content.Intent;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;

import com.termux.shared.termux.TermuxConstants;
import com.termux.terminal.TerminalEmulator;
import com.termux.terminal.TerminalSession;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

/**
 * Runs a command each time Feenty is opened from its icon. By default that is termux-change-repo,
 * and "fdx start" changes it or turns it off.
 *
 * The command is typed into the shell only while an empty prompt is waiting, so that it never lands
 * in a running program or on the end of something the user was typing.
 */
public final class FeentyAutoStart {

    private static final String DEFAULT_COMMAND = "termux-change-repo";
    private static final int CHECK_EVERY_MS = 250;

    private static final Handler HANDLER = new Handler(Looper.getMainLooper());

    private FeentyAutoStart() {}

    public static boolean isOpenedFromIcon(Intent intent) {
        return intent != null && Intent.ACTION_MAIN.equals(intent.getAction())
            && intent.hasCategory(Intent.CATEGORY_LAUNCHER);
    }

    /** Wait up to waitMs for an empty prompt in this session, then run the start command. */
    public static void run(final TerminalSession session, long waitMs) {
        // Only the latest opening counts
        HANDLER.removeCallbacksAndMessages(null);

        final String command = command();
        if (session == null || command.isEmpty()) return;

        final long deadline = SystemClock.uptimeMillis() + waitMs;
        HANDLER.postDelayed(new Runnable() {
            @Override
            public void run() {
                if (!session.isRunning()) return;
                if (isWaitingAtEmptyPrompt(session))
                    session.write(command + "\r");
                else if (SystemClock.uptimeMillis() < deadline)
                    HANDLER.postDelayed(this, CHECK_EVERY_MS);
            }
        }, CHECK_EVERY_MS);
    }

    /** The command from ~/.termux/feenty-start, empty if turned off. */
    private static String command() {
        File file = new File(TermuxConstants.TERMUX_DATA_HOME_DIR_PATH, "feenty-start");
        if (!file.isFile()) return DEFAULT_COMMAND;
        try (BufferedReader reader = new BufferedReader(
            new InputStreamReader(new FileInputStream(file), StandardCharsets.UTF_8))) {
            String line = reader.readLine();
            line = line == null ? "" : line.trim();
            return line.equals("off") ? "" : line;
        } catch (IOException e) {
            return "";
        }
    }

    /**
     * Whether the shell itself is in the foreground and the cursor sits right after a prompt, with
     * nothing typed.
     */
    private static boolean isWaitingAtEmptyPrompt(TerminalSession session) {
        TerminalEmulator emulator = session.getEmulator();
        if (emulator == null || emulator.isAlternateBufferActive() || !isShellInForeground(session.getPid()))
            return false;

        int row = emulator.getCursorRow(), column = emulator.getCursorCol();
        if (column < 2) return false;
        String before = emulator.getScreen().getSelectedText(0, row, column - 1, row);
        String after = emulator.getScreen().getSelectedText(column, row, emulator.mColumns, row);
        String beforeSpace = emulator.getScreen().getSelectedText(column - 1, row, column - 1, row);

        String prompt = before.trim();
        return after.trim().isEmpty() && beforeSpace.trim().isEmpty() && !prompt.isEmpty()
            && "❯$#%".indexOf(prompt.charAt(prompt.length() - 1)) >= 0;
    }

    /** True when no program started by the shell holds the terminal. */
    private static boolean isShellInForeground(int pid) {
        if (pid <= 0) return false;
        try (BufferedReader reader = new BufferedReader(
            new InputStreamReader(new FileInputStream("/proc/" + pid + "/stat"), StandardCharsets.UTF_8))) {
            String line = reader.readLine();
            if (line == null) return false;
            // After the name in parentheses: state, parent, group, session, tty, foreground group
            String[] fields = line.substring(line.lastIndexOf(')') + 2).split(" ");
            return fields[2].equals(fields[5]);
        } catch (IOException | RuntimeException e) {
            return false;
        }
    }

}
