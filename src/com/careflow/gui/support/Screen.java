package com.careflow.gui.support;

import com.careflow.app.Application;
import com.careflow.event.EventType;
import com.careflow.facade.HospitalOperations;
import com.careflow.gui.theme.Theme;

import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;
import java.awt.BorderLayout;

/**
 * Base of every screen. It owns the reference to the facade (the only thing a
 * screen is allowed to talk to) and refreshes itself when the data it shows changes.
 */
public abstract class Screen extends JPanel {

    protected final HospitalOperations hospital;

    protected Screen(Application app, EventType... refreshOn) {
        super(new BorderLayout(0, 18));
        this.hospital = app.hospital();
        setBackground(Theme.BACKGROUND);
        setBorder(new EmptyBorder(24, 32, 24, 32));
        app.events().subscribe(event -> SwingUtilities.invokeLater(() -> {
            if (isShowing()) {
                reload();
            }
        }), refreshOn);
    }

    /** The row of action buttons at the right of the page. Empty when the page has none. */
    protected static JPanel actions(javax.swing.JComponent... buttons) {
        JPanel right = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.RIGHT, 10, 0));
        right.setOpaque(false);
        for (javax.swing.JComponent button : buttons) {
            right.add(button);
        }
        if (buttons.length == 0) {
            right.setPreferredSize(new java.awt.Dimension(0, 0));
        }
        return right;
    }

    /** Re-reads everything this screen shows. Called when it is opened and when relevant data changes. */
    public abstract void reload();
}
