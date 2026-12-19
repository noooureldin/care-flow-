package com.careflow.gui.screens;

import com.careflow.util.Messages;
import com.careflow.app.Application;
import com.careflow.dto.PatientHistory;
import com.careflow.event.EventType;
import com.careflow.gui.components.AppButton;
import com.careflow.gui.components.Card;
import com.careflow.gui.components.Chip;
import com.careflow.gui.components.DataTable;
import com.careflow.gui.components.Fields;
import com.careflow.gui.components.ModernScrollBarUI;
import com.careflow.gui.components.PageBar;
import com.careflow.gui.components.Switch;
import com.careflow.gui.components.Tone;
import com.careflow.gui.support.Formats;
import com.careflow.gui.support.Screen;
import com.careflow.gui.support.SimpleDocumentListener;
import com.careflow.gui.support.UiResults;
import com.careflow.gui.theme.Theme;
import com.careflow.model.Patient;
import com.careflow.security.Permission;

import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.time.LocalDate;
import java.time.Period;
import java.util.List;
import java.util.Optional;

/** Patient directory: search, register, edit, deactivate, and read a patient's history. */
public class PatientsScreen extends Screen {

    private final JTextField search = Fields.search("Search by name, phone or ID", 24);
    private final Switch includeInactive = new Switch("Show inactive");
    private final PageBar pager = new PageBar("patients", 9);
    private List<Patient> found = List.of();
    private final DataTable<Patient> table = new DataTable<>(
            new DataTable.Column<>("ID", Patient::id, 70),
            new DataTable.Column<>("Name", Patient::fullName, 190),
            new DataTable.Column<>("Age", p -> age(p), 50),
            new DataTable.Column<>("Phone", Patient::phone, 120),
            new DataTable.Column<>("Registered", p -> Formats.date(p.registeredOn()), 110),
            new DataTable.Column<>("Status", p -> new Chip(p.active() ? "Active" : "Inactive",
                    p.active() ? Tone.SUCCESS : Tone.NEUTRAL), 90));
    private final PatientFile file = new PatientFile();
    private final AppButton edit = AppButton.secondary("Edit");
    private final AppButton toggle = AppButton.secondary("Deactivate");

    public PatientsScreen(Application app) {
        super(app, EventType.PATIENTS, EventType.APPOINTMENTS, EventType.BILLING, EventType.CONSULTATIONS);
        AppButton add = AppButton.primary("New patient").withIcon(com.careflow.gui.components.Icons.Name.PLUS);
        add.addActionListener(e -> {
            if (PatientDialog.open(this, hospital, Optional.empty())) {
                reload();
            }
        });
        add.availableTo(hospital.can(Permission.PATIENT_EDIT), "Receptionist");
        edit.setVisible(hospital.can(Permission.PATIENT_EDIT));
        toggle.setVisible(hospital.can(Permission.PATIENT_EDIT));
        add(actions(edit, toggle, add), BorderLayout.NORTH);

        search.getDocument().addDocumentListener((SimpleDocumentListener) this::reload);
        includeInactive.addActionListener(e -> reload());
        JPanel tools = new JPanel(new BorderLayout(12, 0));
        tools.setOpaque(false);
        tools.add(search, BorderLayout.CENTER);
        tools.add(includeInactive, BorderLayout.EAST);

        Card listCard = new Card(new BorderLayout(0, 12), 16);
        listCard.add(tools, BorderLayout.NORTH);
        listCard.add(table.component(), BorderLayout.CENTER);
        listCard.add(pager, BorderLayout.SOUTH);
        pager.onPage(page -> showPage(page));
        JScrollPane detailScroll = new JScrollPane(file);
        ModernScrollBarUI.apply(detailScroll);
        detailScroll.getViewport().setBackground(com.careflow.gui.theme.Theme.SURFACE);
        detailScroll.setOpaque(false);
        detailScroll.setBorder(null);
        detailScroll.getViewport().setOpaque(false);
        Card detailCard = new Card(new BorderLayout(0, 8), 16);
        detailCard.add(Fields.heading("Patient file"), BorderLayout.NORTH);
        detailCard.add(detailScroll, BorderLayout.CENTER);
        detailCard.setPreferredSize(new Dimension(380, 0));

        add(listCard, BorderLayout.CENTER);
        add(detailCard, BorderLayout.EAST);

        table.onSelect(this::showDetails);
        table.onDoubleClick(p -> edit.doClick());
        edit.addActionListener(e -> table.selected().ifPresent(p -> {
            if (PatientDialog.open(this, hospital, Optional.of(p))) {
                reload();
            }
        }));
        toggle.addActionListener(e -> table.selected().ifPresent(p -> {
            boolean target = !p.active();
            if (UiResults.report(this, hospital.setPatientActive(p.id(), target),
                    target ? Messages.get("patients-screen.patient-reactivated") : Messages.get("patients-screen.patient-deactivated"))) {
                reload();
            }
        }));
        edit.setToolTipText("Select a patient first");
        toggle.setToolTipText("Select a patient first");
        showDetails(Optional.empty());
    }

    private static String age(Patient p) {
        return String.valueOf(Period.between(p.dateOfBirth(), LocalDate.now()).getYears());
    }

    @Override
    public void reload() {
        hospital.searchPatients(search.getText(), includeInactive.isSelected()).ifOk(rows -> {
            found = rows;
            showPage(pager.currentPage());
        });
    }

    private void showPage(int page) {
        pager.update(page, found.size());
        table.setRows(pager.slice(found));
    }

    private void showDetails(Optional<Patient> selection) {
        edit.setEnabled(selection.isPresent());
        toggle.setEnabled(selection.isPresent());
        selection.ifPresent(p -> toggle.setText(p.active() ? "Deactivate" : "Reactivate"));
        Optional<PatientHistory> history = selection.flatMap(p -> {
            var result = hospital.patientHistory(p.id());
            return result.isOk() ? Optional.of(result.get()) : Optional.<PatientHistory>empty();
        });
        file.show(selection, history, hospital.currency());
    }
}
