package com.careflow.app;

import com.careflow.util.Messages;
import com.careflow.gui.screens.MainFrame;
import com.careflow.gui.support.CrashGuard;
import com.careflow.gui.theme.Theme;
import com.careflow.repository.FileStorageBackend;

import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import java.nio.file.Path;
import java.time.Clock;

/** Entry point. Data lives in the "data" folder next to where the program is started. */
public final class Main {

    private Main() {
    }

    public static void main(String[] args) {
        Path dataDirectory = Path.of(args.length > 0 ? args[0] : "data");
        Application app;
        try {
            app = Bootstrap.build(FileStorageBackend.exclusiveOn(dataDirectory), Clock.systemDefaultZone());
        } catch (RuntimeException e) {
            JOptionPane.showMessageDialog(null, Messages.get("main.could-not-start", e.getMessage()),
                    Messages.get("main.title"), JOptionPane.ERROR_MESSAGE);
            return;
        }
        Application ready = app;
        SwingUtilities.invokeLater(() -> {
            Theme.install();
            MainFrame frame = new MainFrame(ready);
            CrashGuard.install(() -> frame);
            frame.setVisible(true);
            if (!ready.loadWarnings().isEmpty()) {
                JOptionPane.showMessageDialog(frame, String.join("\n", ready.loadWarnings()),
                        Messages.get("main.rows-skipped-title"), JOptionPane.WARNING_MESSAGE);
            }
        });
    }
}
