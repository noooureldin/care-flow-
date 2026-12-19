package com.careflow.gui.support;

import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;

/** A document listener that reacts to any change with one method. */
@FunctionalInterface
public interface SimpleDocumentListener extends DocumentListener {

    void changed();

    @Override
    default void insertUpdate(DocumentEvent e) {
        changed();
    }

    @Override
    default void removeUpdate(DocumentEvent e) {
        changed();
    }

    @Override
    default void changedUpdate(DocumentEvent e) {
        changed();
    }
}
