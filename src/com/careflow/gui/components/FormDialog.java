package com.careflow.gui.components;

import com.careflow.gui.theme.Theme;
import com.careflow.util.Result;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.Window;
import java.util.function.Supplier;

/**
 * A modal form. The action runs when the user confirms; if it returns a failed
 * {@link Result} the problems are listed inside the dialog and it stays open,
 * so the user can correct the form without losing what was typed.
 */
public final class FormDialog {

    private FormDialog() {
    }

    /** @return true if the action succeeded and the dialog was closed by confirming */
    public static boolean show(Component parent, String title, String confirmText,
                               JComponent content, Supplier<Result<?>> action) {
        Window owner = SwingUtilities.getWindowAncestor(parent);
        JDialog dialog = new JDialog(owner, title, JDialog.ModalityType.APPLICATION_MODAL);
        boolean[] done = {false};

        JPanel root = new JPanel(new BorderLayout(0, 12));
        root.setBackground(Theme.SURFACE);
        root.setBorder(BorderFactory.createEmptyBorder(20, 24, 16, 24));

        JLabel heading = Fields.heading(title);
        root.add(heading, BorderLayout.NORTH);

        JPanel centre = new JPanel();
        centre.setOpaque(false);
        centre.setLayout(new BoxLayout(centre, BoxLayout.Y_AXIS));
        content.setAlignmentX(0f);
        centre.add(content);
        JPanel problems = new JPanel();
        problems.setLayout(new BoxLayout(problems, BoxLayout.Y_AXIS));
        problems.setBackground(Theme.DANGER_SOFT);
        problems.setBorder(BorderFactory.createEmptyBorder(8, 12, 8, 12));
        problems.setAlignmentX(0f);
        problems.setVisible(false);
        centre.add(problems);
        root.add(centre, BorderLayout.CENTER);

        AppButton confirm = AppButton.primary(confirmText);
        AppButton cancel = AppButton.secondary("Cancel");
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        buttons.setOpaque(false);
        buttons.add(cancel);
        buttons.add(confirm);
        root.add(buttons, BorderLayout.SOUTH);

        cancel.addActionListener(e -> dialog.dispose());
        confirm.addActionListener(e -> {
            Result<?> result = action.get();
            if (result.isOk()) {
                done[0] = true;
                dialog.dispose();
                return;
            }
            problems.removeAll();
            for (String message : result.errors()) {
                JLabel line = new JLabel("•  " + message);
                line.setFont(Theme.SMALL);
                line.setForeground(Theme.DANGER);
                problems.add(line);
            }
            problems.setVisible(true);
            dialog.pack();
        });
        dialog.getRootPane().setDefaultButton(confirm);
        dialog.setContentPane(root);
        dialog.pack();
        dialog.setMinimumSize(new java.awt.Dimension(420, 0));
        dialog.setLocationRelativeTo(owner);
        dialog.setVisible(true);
        return done[0];
    }

    /** A simple yes/no question in the same style. */
    public static boolean confirm(Component parent, String title, String question, String confirmText) {
        JLabel label = new JLabel("<html><body style='width:300px'>" + question + "</body></html>");
        label.setFont(Theme.BODY);
        return show(parent, title, confirmText, label, () -> Result.done());
    }

    /** A message the user only has to acknowledge. */
    public static void inform(Component parent, String title, String message) {
        JLabel label = new JLabel("<html><body style='width:320px'>" + message.replace("\n", "<br>") + "</body></html>");
        label.setFont(Theme.BODY);
        Box box = Box.createVerticalBox();
        box.add(label);
        show(parent, title, "OK", box, () -> Result.done());
    }
}
