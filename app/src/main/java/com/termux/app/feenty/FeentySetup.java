package com.termux.app.feenty;

import android.content.Context;
import android.system.Os;

import com.termux.shared.logger.Logger;
import com.termux.shared.termux.TermuxConstants;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Arrays;
import java.util.List;

/**
 * Installs the Feenty additions on top of the Termux bootstrap: the {@code fdx} command (another name
 * for {@code pkg}), the shell prompt, the menu colors and the welcome message.
 */
public final class FeentySetup {

    private static final String LOG_TAG = "FeentySetup";

    private static final String SHELL_SETUP_DIR = TermuxConstants.TERMUX_ETC_PREFIX_DIR_PATH + "/feenty";
    private static final String SHELL_SETUP_PATH = SHELL_SETUP_DIR + "/shell.sh";
    private static final String SHELL_SETUP_HOOK = "[ -r " + SHELL_SETUP_PATH + " ] && . " + SHELL_SETUP_PATH;

    /** SHA-256 of the welcome messages shipped by earlier builds, replaced only while unmodified. */
    private static final List<String> OLD_MOTD_SHA256 = Arrays.asList(
        "f3ffd5556c8077fbde7c26e2769ca1ee9add8bd3f7dd77a9cb60960df5c9a5e2",
        "a563a70e190e3993ad4f7e94d03ddcfcc86fbb9eaf2b3f15cf1ffd4b406c49a0",
        "3e52694325a8da93e7e13f64252601f081d210ca93b5a6f51ede47b72072d1f9",
        "b596d44e456cbdc8c8bdd9afd2524ddf73a1d3c01276fee0a3e2b941766160e2");

    private FeentySetup() {}

    /** Safe to call on every app start. Does nothing until the bootstrap has been installed. */
    public static synchronized void apply(Context context) {
        File bashrc = new File(TermuxConstants.TERMUX_ETC_PREFIX_DIR_PATH, "bash.bashrc");
        if (!bashrc.isFile()) return;

        try {
            // Owned by Feenty, so always refreshed to match the installed app version.
            copyAsset(context, "feenty/fdx", new File(TermuxConstants.TERMUX_BIN_PREFIX_DIR_PATH, "fdx"), 0700);
            // shell.sh reads the other two, so it comes last.
            copyAsset(context, "feenty/xp.sh", new File(SHELL_SETUP_DIR, "xp.sh"), 0600);
            copyAsset(context, "feenty/dialogrc", new File(SHELL_SETUP_DIR, "dialogrc"), 0600);
            copyAsset(context, "feenty/shell.sh", new File(SHELL_SETUP_PATH), 0600);

            // bash.bashrc can be replaced by a package upgrade, so the hook is checked each time.
            String content = new String(readAll(new FileInputStream(bashrc)), StandardCharsets.UTF_8);
            if (!content.contains(SHELL_SETUP_HOOK)) {
                try (OutputStream out = new FileOutputStream(bashrc, true)) {
                    out.write(("\n# Feenty\n" + SHELL_SETUP_HOOK + "\n").getBytes(StandardCharsets.UTF_8));
                }
            }

            // Belongs to the user once created or edited.
            File motd = new File(TermuxConstants.TERMUX_DATA_HOME_DIR_PATH, "motd.sh");
            if (!motd.exists() || OLD_MOTD_SHA256.contains(sha256(motd))) copyAsset(context, "feenty/motd.sh", motd, 0700);

            introduceQuest();
        } catch (Exception e) {
            Logger.logStackTraceWithMessage(LOG_TAG, "Failed to apply Feenty setup", e);
        }
    }

    /**
     * The Quest look takes the place of an earlier choice of style, once. "fdx visual" switches back
     * and the choice then stays.
     */
    private static void introduceQuest() throws IOException {
        // ~/.termux
        File settings = new File(TermuxConstants.TERMUX_DATA_HOME_DIR_PATH);
        File introduced = new File(settings, "feenty-quest");
        if (introduced.exists()) return;
        if (!settings.isDirectory() && !settings.mkdirs())
            throw new IOException("Failed to create directory " + settings);
        File style = new File(settings, "feenty-style");
        if (style.exists() && !style.delete()) throw new IOException("Failed to delete " + style);
        if (!introduced.createNewFile()) throw new IOException("Failed to create " + introduced);
    }

    private static String sha256(File file) throws Exception {
        byte[] digest = MessageDigest.getInstance("SHA-256").digest(readAll(new FileInputStream(file)));
        StringBuilder hex = new StringBuilder();
        for (byte b : digest) hex.append(String.format("%02x", b));
        return hex.toString();
    }

    private static void copyAsset(Context context, String asset, File target, int mode) throws Exception {
        File parent = target.getParentFile();
        if (parent != null && !parent.isDirectory() && !parent.mkdirs())
            throw new IOException("Failed to create directory " + parent);

        byte[] data = readAll(context.getAssets().open(asset));
        // Write next to the target and rename, so a running script is never half written.
        File temp = new File(target.getPath() + ".tmp");
        try (OutputStream out = new FileOutputStream(temp)) {
            out.write(data);
        }
        Os.chmod(temp.getAbsolutePath(), mode);
        Os.rename(temp.getAbsolutePath(), target.getAbsolutePath());
    }

    private static byte[] readAll(InputStream input) throws IOException {
        try (InputStream in = input) {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buffer = new byte[4096];
            int read;
            while ((read = in.read(buffer)) != -1) out.write(buffer, 0, read);
            return out.toByteArray();
        }
    }

}
