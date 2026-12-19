package com.careflow.gui.screens;

import com.careflow.util.Messages;
import com.careflow.app.Application;
import com.careflow.dto.ConsultationWorkspace;
import com.careflow.dto.QueueView;
import com.careflow.event.EventType;
import com.careflow.gui.components.AppButton;
import com.careflow.gui.components.Card;
import com.careflow.gui.components.Fields;
import com.careflow.gui.components.FormDialog;
import com.careflow.gui.components.Icons;
import com.careflow.gui.components.ModernScrollBarUI;
import com.careflow.gui.components.SegmentedTabs;
import com.careflow.gui.support.Screen;
import com.careflow.gui.support.UiResults;
import com.careflow.model.QueueStatus;
import com.careflow.model.Role;
import com.careflow.util.Money;
import com.careflow.util.Result;

import javax.swing.BoxLayout;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.util.List;
import java.util.Optional;

/**
 * The doctor's workspace for the patient currently in the room. The screen decides
 * which page to show and runs the save and complete steps; the record fields, the
 * tests, the prescription and the patient summary are panels of their own.
 */
public class ConsultationScreen extends Screen {

    private static final String EMPTY = "empty";
    private static final String ACTIVE = "active";

    private final String doctorId;
    private final CardLayout cards = new CardLayout();
    private final JPanel root = new JPanel(cards);
    private final AppButton startCalled = AppButton.primary("Start consultation for the called patient");

    private final ConsultationRecordForm record = new ConsultationRecordForm();
    private final PatientSummaryPanel patient = new PatientSummaryPanel();
    private final TestsPanel tests;
    private final PrescriptionPanel prescription;
    private ConsultationWorkspace workspace;

    public ConsultationScreen(Application app) {
        super(app, EventType.CONSULTATIONS, EventType.QUEUE);
        var user = hospital.currentUser().orElseThrow();
        doctorId = user.role() == Role.DOCTOR ? user.doctorId() : null;
        tests = new TestsPanel(hospital, this::consultationId, price -> Money.format(price, hospital.currency()), this::reload);
        prescription = new PrescriptionPanel(hospital, this::consultationId);
        root.setOpaque(false);
        root.add(emptyPage(), EMPTY);
        root.add(activePage(), ACTIVE);
        add(root, BorderLayout.CENTER);
        cards.show(root, EMPTY);
    }

    private String consultationId() {
        return workspace.consultation().id();
    }

    private JPanel emptyPage() {
        Card card = new Card(new BorderLayout(0, 14), 32);
        JPanel stack = new JPanel();
        stack.setOpaque(false);
        stack.setLayout(new BoxLayout(stack, BoxLayout.Y_AXIS));
        boolean doctor = doctorId != null;
        var title = Fields.heading(doctor ? "No consultation in progress" : "Consultations are held by doctors");
        var hint = Fields.muted(doctor
                ? "Call the next patient from the Patient Queue page, then start the consultation here."
                : "Sign in with a doctor account (for example ahmed.hassan) to examine patients, record diagnoses and prescribe.");
        title.setAlignmentX(0f);
        hint.setAlignmentX(0f);
        startCalled.setAlignmentX(0f);
        stack.add(title);
        stack.add(javax.swing.Box.createVerticalStrut(6));
        stack.add(hint);
        stack.add(javax.swing.Box.createVerticalStrut(18));
        stack.add(startCalled);
        startCalled.setVisible(doctor);
        card.add(stack, BorderLayout.NORTH);
        startCalled.addActionListener(e -> startCalledPatient());
        return card;
    }

    private JPanel activePage() {
        JScrollPane summaryScroll = new JScrollPane(patient.details());
        ModernScrollBarUI.apply(summaryScroll);
        summaryScroll.setBorder(null);
        summaryScroll.setOpaque(false);
        summaryScroll.getViewport().setOpaque(false);
        Card side = new Card(new BorderLayout(0, 10), 16);
        side.add(Fields.heading("Patient summary"), BorderLayout.NORTH);
        side.add(summaryScroll, BorderLayout.CENTER);
        side.setPreferredSize(new Dimension(340, 0));

        SegmentedTabs tabs = new SegmentedTabs()
                .addTab("Examination", record.examinationTab())
                .addTab("Diagnosis", record.diagnosisTab())
                .addTab("Tests", tests)
                .addTab("Prescription", prescription);
        Card main = new Card(new BorderLayout(0, 14), 18);
        main.add(tabs, BorderLayout.CENTER);

        JPanel lower = new JPanel(new BorderLayout(16, 0));
        lower.setOpaque(false);
        lower.add(side, BorderLayout.WEST);
        lower.add(main, BorderLayout.CENTER);
        JPanel page = new JPanel(new BorderLayout(0, 16));
        page.setOpaque(false);
        page.add(headerCard(), BorderLayout.NORTH);
        page.add(lower, BorderLayout.CENTER);
        return page;
    }

    private Card headerCard() {
        AppButton save = AppButton.secondary("Save record");
        AppButton complete = new AppButton("Complete Visit", AppButton.Style.SUCCESS).withIcon(Icons.Name.CHECK);
        save.addActionListener(e -> {
            if (saveRecord()) {
                UiResults.report(this, Result.done(), Messages.get("consultation-screen.record-saved"));
            }
        });
        complete.addActionListener(e -> complete());
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);
        actions.add(save);
        actions.add(complete);
        Card header = new Card(new BorderLayout(16, 0), 12);
        header.add(patient.header(), BorderLayout.CENTER);
        header.add(actions, BorderLayout.EAST);
        return header;
    }

    private boolean saveRecord() {
        return UiResults.report(this, hospital.saveConsultation(consultationId(), record.toForm()), null);
    }

    private void complete() {
        if (!saveRecord()) {
            return;
        }
        if (prescription.needsSaving() && !prescription.save()) {
            return;
        }
        String name = workspace.patient().fullName();
        if (!FormDialog.confirm(this, "Complete consultation",
                "Finish the consultation of <b>" + name + "</b>? The record can no longer be edited, and the visit is invoiced.",
                "Complete")) {
            return;
        }
        if (UiResults.report(this, hospital.completeConsultation(consultationId()), Messages.get("consultation-screen.consultation-completed"))) {
            reload();
        }
    }

    private void startCalledPatient() {
        Optional<QueueView> called = hospital.queue(doctorId)
                .map(snapshot -> snapshot.entries().stream()
                        .filter(v -> v.entry().status() == QueueStatus.CALLED).findFirst())
                .orElse(Optional.empty());
        if (called.isEmpty()) {
            UiResults.report(this, Result.fail(Messages.get("consultation-screen.no-patient-has-been-called")), null);
            return;
        }
        if (UiResults.report(this, hospital.startConsultation(called.get().entry().id()), Messages.get("consultation-screen.consultation-started"))) {
            reload();
        }
    }

    @Override
    public void reload() {
        if (doctorId == null) {
            cards.show(root, EMPTY);
            startCalled.setEnabled(false);
            return;
        }
        Optional<ConsultationWorkspace> open = hospital.openConsultation(doctorId).orElse(Optional.empty());
        if (open.isEmpty()) {
            workspace = null;
            cards.show(root, EMPTY);
            return;
        }
        boolean sameVisit = workspace != null && workspace.consultation().id().equals(open.get().consultation().id());
        workspace = open.get();
        prescription.showCatalogue(hospital.medications("").orElse(List.of()));
        tests.show(workspace.consultation().tests());
        if (!sameVisit) {
            record.fill(workspace.consultation());
            prescription.load(workspace.prescription());
        }
        patient.show(workspace);
        cards.show(root, ACTIVE);
    }
}
