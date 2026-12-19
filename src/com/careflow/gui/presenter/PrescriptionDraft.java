package com.careflow.gui.presenter;

import com.careflow.dto.PrescriptionLine;

import java.util.ArrayList;
import java.util.List;

/**
 * The prescription the doctor is still composing on the consultation screen.
 * It knows whether there is anything unsaved, so completing a consultation can
 * save a pending prescription first. Holds no Swing.
 */
public final class PrescriptionDraft {

    private final List<PrescriptionLine> lines = new ArrayList<>();
    private boolean unsaved;

    /** Replaces the draft with lines that are already saved. */
    public void load(List<PrescriptionLine> saved) {
        lines.clear();
        lines.addAll(saved);
        unsaved = false;
    }

    public void add(PrescriptionLine line) {
        lines.add(line);
        unsaved = true;
    }

    public void remove(PrescriptionLine line) {
        lines.remove(line);
        unsaved = true;
    }

    public void markSaved() {
        unsaved = false;
    }

    /** True when the doctor changed a non-empty draft since it was last saved. */
    public boolean needsSaving() {
        return unsaved && !lines.isEmpty();
    }

    /** A copy, so the caller cannot change the draft by accident. */
    public List<PrescriptionLine> lines() {
        return List.copyOf(lines);
    }
}
