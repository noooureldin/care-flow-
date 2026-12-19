package com.careflow.gui.support;

import com.careflow.util.Messages;
import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import java.awt.Component;
import java.util.function.Supplier;

/**
 * The last line of defence for failures nobody planned for. A bug or an
 * unreadable file inside a button handler would otherwise only print to the
 * console and leave the user staring at a screen that did nothing. This turns
 * it into a message, and the program keeps running. Writes are rolled back by
 * the data store, so a failed action leaves no half-saved data behind.
 */
public final class CrashGuard {

    private CrashGuard() {
    }

    public static void install(Supplier<Component> window) {
        Thread.setDefaultUncaughtExceptionHandler((thread, error) -> SwingUtilities.invokeLater(() ->
                JOptionPane.showMessageDialog(window.get(), message(error), Messages.get("crash-guard.title"), JOptionPane.ERROR_MESSAGE)));
    }

    /** What the user reads: the problem in one line and the reassurance, never a stack trace. */
    static String message(Throwable error) {
        String reason = error.getMessage() == null || error.getMessage().isBlank()
                ? error.getClass().getSimpleName() : error.getMessage();
        return Messages.get("crash-guard.message", reason);
    }
}
