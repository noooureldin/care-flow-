package com.careflow.gui.screens;

import com.careflow.dto.ConsultationWorkspace;
import com.careflow.gui.components.Fields;
import com.careflow.gui.support.Formats;
import com.careflow.gui.theme.Theme;
import com.careflow.model.Consultation;
import com.careflow.model.Patient;

import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.BorderLayout;

/** What the doctor sees about the patient in the room: the name strip on top and allergies and past visits beside the record. */
final class PatientSummaryPanel {

    private final JPanel header = new JPanel(new BorderLayout(14, 0));
    private final JPanel details = new JPanel();

    PatientSummaryPanel() {
        header.setOpaque(false);
        details.setOpaque(false);
        details.setLayout(new BoxLayout(details, BoxLayout.Y_AXIS));
    }

    /** The patient's avatar, name and one line of facts. */
    JPanel header() {
        return header;
    }

    /** Allergies and previous visits. */
    JPanel details() {
        return details;
    }

    void show(ConsultationWorkspace w) {
        showHeader(w);
        showDetails(w);
    }

    private void showHeader(ConsultationWorkspace w) {
        Patient p = w.patient();
        header.removeAll();
        header.add(new PatientFile.Avatar(PatientFile.initials(p.fullName())), BorderLayout.WEST);
        JPanel text = new JPanel();
        text.setOpaque(false);
        text.setLayout(new BoxLayout(text, BoxLayout.Y_AXIS));
        text.add(Fields.heading(p.fullName()));
        text.add(Fields.muted(w.patientAge() + " years  •  " + p.id() + "  •  " + w.departmentName()));
        header.add(text, BorderLayout.CENTER);
        header.revalidate();
        header.repaint();
    }

    private void showDetails(ConsultationWorkspace w) {
        boolean noAllergies = w.patient().allergies().isBlank();
        details.removeAll();
        JLabel allergyTitle = PatientFile.section("Allergies");
        allergyTitle.setForeground(Theme.DANGER);
        details.add(allergyTitle);
        JLabel allergies = new JLabel(noAllergies ? "None recorded" : w.patient().allergies());
        allergies.setFont(noAllergies ? Theme.BODY : Theme.BOLD);
        allergies.setForeground(noAllergies ? Theme.MUTED : Theme.DANGER);
        allergies.setAlignmentX(0f);
        details.add(allergies);
        details.add(Box.createVerticalStrut(16));
        JLabel visitsTitle = PatientFile.section("Previous visits");
        visitsTitle.setForeground(Theme.PRIMARY);
        details.add(visitsTitle);
        if (w.previousVisits().isEmpty()) {
            details.add(PatientFile.note("First visit."));
        }
        for (Consultation c : w.previousVisits()) {
            details.add(PatientFile.row(Formats.date(c.startedAt().toLocalDate()) + "  •  "
                    + (c.diagnosis().isBlank() ? "no diagnosis" : c.diagnosis()), null));
        }
        details.add(Box.createVerticalGlue());
        details.revalidate();
        details.repaint();
    }
}
