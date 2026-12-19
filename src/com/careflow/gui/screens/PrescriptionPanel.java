package com.careflow.gui.screens;

import com.careflow.util.Messages;
import com.careflow.dto.PrescriptionLine;
import com.careflow.facade.ConsultationOperations;
import com.careflow.gui.components.AppButton;
import com.careflow.gui.components.DataTable;
import com.careflow.gui.components.Fields;
import com.careflow.gui.presenter.PrescriptionDraft;
import com.careflow.gui.support.Inputs;
import com.careflow.gui.support.UiResults;
import com.careflow.model.Medication;
import com.careflow.model.Prescription;
import com.careflow.util.Result;

import javax.swing.BoxLayout;
import javax.swing.JComboBox;
import javax.swing.JPanel;
import javax.swing.JTextField;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/** The prescription being composed: a line entry form, the lines so far, and saving. */
final class PrescriptionPanel extends JPanel {

    private final ConsultationOperations hospital;
    private final Supplier<String> consultationId;
    private final PrescriptionDraft draft = new PrescriptionDraft();
    private final DataTable<PrescriptionLine> lines;
    private final JComboBox<Medication> medication =
            Fields.combo(new ArrayList<>(), m -> m.name() + "  (" + m.stock() + " in stock)");
    private final JTextField dosage = Fields.text(10);
    private final JTextField timesPerDay = Fields.text(4);
    private final JTextField days = Fields.text(4);
    private final JTextField quantity = Fields.text(4);
    private final JTextField instructions = Fields.text(14);
    private List<Medication> catalogue = List.of();

    PrescriptionPanel(ConsultationOperations hospital, Supplier<String> consultationId) {
        super(new BorderLayout(0, 12));
        this.hospital = hospital;
        this.consultationId = consultationId;
        setOpaque(false);
        lines = new DataTable<>(
                new DataTable.Column<>("Medication", l -> nameOf(l.medicationId()), 200),
                new DataTable.Column<>("Dosage", PrescriptionLine::dosage, 90),
                new DataTable.Column<>("Per day", l -> String.valueOf(l.timesPerDay()), 70),
                new DataTable.Column<>("Days", l -> String.valueOf(l.durationDays()), 60),
                new DataTable.Column<>("Quantity", l -> String.valueOf(l.quantity()), 80),
                new DataTable.Column<>("Instructions", PrescriptionLine::instructions, 180));

        AppButton addLine = AppButton.secondary("Add line");
        AppButton removeLine = AppButton.secondary("Remove selected");
        AppButton saveRx = AppButton.primary("Save prescription");
        addLine.addActionListener(e -> addLine());
        removeLine.addActionListener(e -> lines.selected().ifPresent(l -> {
            draft.remove(l);
            lines.setRows(draft.lines());
        }));
        saveRx.addActionListener(e -> {
            if (save()) {
                UiResults.report(this, Result.done(), Messages.get("prescription-panel.prescription-saved"));
            }
        });
        JPanel row1 = row();
        row1.add(Fields.labelled("Medication", medication));
        row1.add(Fields.labelled("Dosage", dosage));
        row1.add(Fields.labelled("Per day", timesPerDay));
        row1.add(Fields.labelled("Days", days));
        row1.add(Fields.labelled("Quantity", quantity));
        JPanel row2 = row();
        row2.add(Fields.labelled("Instructions (optional)", instructions));
        row2.add(addLine);
        row2.add(removeLine);
        row2.add(saveRx);
        JPanel form = new JPanel();
        form.setOpaque(false);
        form.setLayout(new BoxLayout(form, BoxLayout.Y_AXIS));
        form.add(row1);
        form.add(javax.swing.Box.createVerticalStrut(6));
        form.add(row2);
        add(form, BorderLayout.NORTH);
        add(lines.component(), BorderLayout.CENTER);
    }

    private static JPanel row() {
        JPanel p = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        p.setOpaque(false);
        return p;
    }

    /** Offers these medications in the drop-down. */
    void showCatalogue(List<Medication> medications) {
        catalogue = medications;
        medication.removeAllItems();
        medications.forEach(medication::addItem);
    }

    /** Replaces the draft with what is already saved for the visit, or an empty draft when nothing is. */
    void load(Prescription saved) {
        draft.load(saved == null ? List.of() : saved.items().stream()
                .map(i -> new PrescriptionLine(i.medicationId(), i.dosage(), i.timesPerDay(), i.durationDays(),
                        i.instructions(), i.quantity()))
                .toList());
        lines.setRows(draft.lines());
    }

    boolean needsSaving() {
        return draft.needsSaving();
    }

    /** Saves the draft and reports a problem to the user; returns whether it was saved. */
    boolean save() {
        Result<?> result = hospital.prescribe(consultationId.get(), draft.lines());
        if (UiResults.report(this, result, null)) {
            draft.markSaved();
            return true;
        }
        return false;
    }

    private String nameOf(String medicationId) {
        return catalogue.stream().filter(m -> m.id().equals(medicationId)).map(Medication::name)
                .findFirst().orElse(medicationId);
    }

    private void addLine() {
        Inputs in = new Inputs();
        Medication m = (Medication) medication.getSelectedItem();
        PrescriptionLine line = new PrescriptionLine(m == null ? null : m.id(), dosage.getText(),
                in.integer("Times per day", timesPerDay.getText()), in.integer("Days", days.getText()),
                instructions.getText(), in.integer("Quantity", quantity.getText()));
        if (in.hasProblems()) {
            UiResults.report(this, Result.fail(in.problems()), null);
            return;
        }
        draft.add(line);
        lines.setRows(draft.lines());
        dosage.setText("");
        instructions.setText("");
    }
}
