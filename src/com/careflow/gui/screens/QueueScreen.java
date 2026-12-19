package com.careflow.gui.screens;

import com.careflow.util.Messages;
import com.careflow.app.Application;
import com.careflow.dto.AppointmentView;
import com.careflow.dto.QueueSnapshot;
import com.careflow.dto.QueueView;
import com.careflow.event.EventType;
import com.careflow.gui.components.AppButton;
import com.careflow.gui.components.Card;
import com.careflow.gui.components.Chip;
import com.careflow.gui.components.DataTable;
import com.careflow.gui.components.Fields;
import com.careflow.gui.components.FormDialog;
import com.careflow.gui.components.StatCard;
import com.careflow.gui.support.Formats;
import com.careflow.gui.support.Screen;
import com.careflow.gui.support.UiResults;
import com.careflow.gui.theme.Theme;
import com.careflow.model.AppointmentStatus;
import com.careflow.model.Doctor;
import com.careflow.model.Priority;
import com.careflow.model.QueueStatus;
import com.careflow.model.Role;
import com.careflow.security.Permission;
import com.careflow.util.DisplayNames;
import com.careflow.util.Result;

import javax.swing.JComboBox;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Today's waiting room: check patients in, call the next one, handle no-response. */
public class QueueScreen extends Screen {

    private final JComboBox<Doctor> doctorBox;
    private final StatCard waiting = new StatCard("Waiting", Theme.ORANGE, com.careflow.gui.components.Icons.Name.LIST);
    private final StatCard called = new StatCard("Called", Theme.INFO, com.careflow.gui.components.Icons.Name.CALENDAR);
    private final StatCard inRoom = new StatCard("In Consultation", Theme.ACCENT, com.careflow.gui.components.Icons.Name.PERSON);
    private final StatCard average = new StatCard("Avg. Wait", Theme.PURPLE, com.careflow.gui.components.Icons.Name.CLOCK);
    private final DataTable<QueueView> table = new DataTable<>(
            new DataTable.Column<>("Token", v -> v.entry().token(), 80),
            new DataTable.Column<>("Patient", QueueView::patientName, 180),
            new DataTable.Column<>("Doctor", QueueView::doctorName, 150),
            new DataTable.Column<>("Priority", v -> new Chip(v.entry().priority().label(), Formats.tone(v.entry().priority())), 100),
            new DataTable.Column<>("Status", v -> new Chip(v.entry().status().label(), Formats.tone(v.entry().status())), 130),
            new DataTable.Column<>("Position", v -> v.position() == 0 ? "-" : "#" + v.position(), 70),
            new DataTable.Column<>("Waiting", v -> v.waitMinutes() + " min", 80),
            new DataTable.Column<>("Missed calls", v -> String.valueOf(v.entry().missedCalls()), 90));
    private final AppButton callNext = new AppButton("Call Next Patient", AppButton.Style.ACCENT).withIcon(com.careflow.gui.components.Icons.Name.ARROW_RIGHT);
    private final AppButton noResponse = AppButton.secondary("No response");
    private final AppButton start = AppButton.primary("Start consultation");
    private final AppButton priority = AppButton.secondary("Change priority");
    private final AppButton checkIn = AppButton.primary("Check in patient").withIcon(com.careflow.gui.components.Icons.Name.PLUS);
    private final String ownDoctorId;
    private boolean loading;

    public QueueScreen(Application app) {
        super(app, EventType.QUEUE, EventType.APPOINTMENTS, EventType.CONSULTATIONS);
        var user = hospital.currentUser().orElseThrow();
        ownDoctorId = user.role() == Role.DOCTOR ? user.doctorId() : null;

        applyRolePermissions();
        add(actions(checkIn), BorderLayout.NORTH);

        List<Doctor> doctors = new ArrayList<>();
        doctorBox = Fields.combo(doctors, d -> DisplayNames.doctor(d.fullName()), "All doctors");
        doctorBox.setPreferredSize(new Dimension(230, 40));
        doctorBox.addActionListener(e -> {
            if (!loading) {
                reload();
            }
        });

        JPanel header = new JPanel(new BorderLayout(0, 14));
        header.setOpaque(false);
        header.add(titleRow(), BorderLayout.NORTH);
        header.add(toolRow(), BorderLayout.SOUTH);
        Card card = new Card(new BorderLayout(0, 12), 16);
        card.add(header, BorderLayout.NORTH);
        card.add(table.component(), BorderLayout.CENTER);
        JPanel centre = new JPanel(new BorderLayout(0, 16));
        centre.setOpaque(false);
        centre.add(statsRow(), BorderLayout.NORTH);
        centre.add(card, BorderLayout.CENTER);
        add(centre, BorderLayout.CENTER);

        wireActions();
    }

    private void applyRolePermissions() {
        noResponse.setVisible(hospital.can(Permission.QUEUE_CALL));
        start.setVisible(hospital.can(Permission.CONSULTATION_PERFORM));
        priority.setVisible(hospital.can(Permission.QUEUE_MANAGE));
        checkIn.availableTo(hospital.can(Permission.QUEUE_MANAGE), "Receptionist");
        callNext.availableTo(hospital.can(Permission.QUEUE_CALL), "Doctor");
    }

    private JPanel statsRow() {
        JPanel stats = new JPanel(new GridLayout(1, 4, 16, 0));
        stats.setOpaque(false);
        stats.add(waiting);
        stats.add(called);
        stats.add(inRoom);
        stats.add(average);
        return stats;
    }

    private JPanel titleRow() {
        JPanel titleRow = new JPanel(new BorderLayout());
        titleRow.setOpaque(false);
        JPanel titles = new JPanel();
        titles.setOpaque(false);
        titles.setLayout(new javax.swing.BoxLayout(titles, javax.swing.BoxLayout.Y_AXIS));
        titles.add(Fields.heading("Live Patient Queue"));
        titles.add(Fields.muted("Updates by itself while patients check in and are called"));
        titleRow.add(titles, BorderLayout.WEST);
        JPanel callWrap = new JPanel(new java.awt.GridBagLayout());
        callWrap.setOpaque(false);
        callNext.setPreferredSize(new Dimension(210, 46));
        callWrap.add(callNext);
        titleRow.add(callWrap, BorderLayout.EAST);
        return titleRow;
    }

    private JPanel toolRow() {
        JPanel tools = new JPanel(new BorderLayout());
        tools.setOpaque(false);
        JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        left.setOpaque(false);
        left.add(doctorBox);
        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        right.setOpaque(false);
        right.add(priority);
        right.add(noResponse);
        right.add(start);
        tools.add(left, BorderLayout.WEST);
        tools.add(right, BorderLayout.EAST);
        return tools;
    }

    private void wireActions() {
        table.onSelect(s -> updateButtons());
        callNext.addActionListener(e -> doctorId().ifPresentOrElse(id -> {
            Result<?> r = hospital.callNext(id);
            if (UiResults.report(this, r, Messages.get("queue-screen.next-patient-called"))) {
                reload();
            }
        }, () -> UiResults.report(this, Result.fail(Messages.get("queue-screen.choose-a-doctor-first")), null)));
        noResponse.addActionListener(e -> table.selected().ifPresent(v -> {
            if (UiResults.report(this, hospital.reportNoResponse(v.entry().id()), Messages.get("queue-screen.no-response-recorded"))) {
                reload();
            }
        }));
        start.addActionListener(e -> table.selected().ifPresent(v -> {
            if (UiResults.report(this, hospital.startConsultation(v.entry().id()),
                    Messages.get("queue-screen.consultation-started-open-the-consultation"))) {
                reload();
            }
        }));
        priority.addActionListener(e -> table.selected().ifPresent(this::changePriority));
        checkIn.addActionListener(e -> {
            if (checkInDialog()) {
                reload();
            }
        });
    }

    private Optional<String> doctorId() {
        if (ownDoctorId != null) {
            return Optional.of(ownDoctorId);
        }
        Doctor d = (Doctor) doctorBox.getSelectedItem();
        return d == null ? Optional.empty() : Optional.of(d.id());
    }

    private void updateButtons() {
        Optional<QueueView> sel = table.selected();
        QueueStatus status = sel.map(v -> v.entry().status()).orElse(null);
        noResponse.setEnabled(status == QueueStatus.CALLED);
        start.setEnabled(status == QueueStatus.CALLED);
        priority.setEnabled(status == QueueStatus.WAITING);
        callNext.setEnabled(hospital.can(Permission.QUEUE_CALL) && doctorId().isPresent());
    }

    private void changePriority(QueueView view) {
        JComboBox<Priority> box = Fields.combo(List.of(Priority.values()), Priority::label);
        box.setSelectedItem(view.entry().priority());
        Fields.Form form = new Fields.Form().add("Priority for " + view.patientName(), box);
        form.setPreferredSize(new Dimension(380, 80));
        if (FormDialog.show(this, "Change priority", "Save", form, () -> {
            Result<?> r = hospital.changePriority(view.entry().id(), (Priority) box.getSelectedItem());
            if (r.isOk()) {
                UiResults.report(this, r, Messages.get("queue-screen.priority-updated"));
            }
            return r;
        })) {
            reload();
        }
    }

    private boolean checkInDialog() {
        List<AppointmentView> due = hospital.appointments(LocalDate.now(), LocalDate.now(), null).orElse(List.of()).stream()
                .filter(v -> v.appointment().status() == AppointmentStatus.BOOKED).toList();
        JComboBox<AppointmentView> box = Fields.combo(due, v -> Formats.time(v.appointment().startTime()) + "  "
                + v.patientName() + "  -  " + v.doctorName());
        JComboBox<Object> prio = Fields.combo(java.util.Arrays.<Object>asList("Automatic (by age)", Priority.NORMAL, Priority.HIGH, Priority.URGENT),
                o -> o instanceof Priority p ? p.label() : String.valueOf(o));
        Fields.Form form = new Fields.Form()
                .add("Today's booked appointments", box)
                .add("Priority", prio);
        form.setPreferredSize(new Dimension(500, 160));
        return FormDialog.show(this, "Check in patient", "Check in", form, () -> {
            AppointmentView v = (AppointmentView) box.getSelectedItem();
            if (v == null) {
                return Result.fail(Messages.get("queue-screen.there-are-no-booked-appointments"));
            }
            Priority chosen = prio.getSelectedItem() instanceof Priority p ? p : null;
            Result<?> r = hospital.checkIn(v.appointment().id(), chosen);
            if (r.isOk()) {
                UiResults.report(this, r, Messages.get("queue-screen.checked-in"));
            }
            return r;
        });
    }

    @Override
    public void reload() {
        String keep = doctorBox.getSelectedItem() instanceof Doctor d ? d.id() : null;
        loading = true;
        doctorBox.removeAllItems();
        if (ownDoctorId == null) {
            doctorBox.addItem(null);
        }
        for (Doctor d : hospital.doctors(null, false).orElse(List.of())) {
            if (ownDoctorId == null || d.id().equals(ownDoctorId)) {
                doctorBox.addItem(d);
                if (d.id().equals(keep) || ownDoctorId != null) {
                    doctorBox.setSelectedItem(d);
                }
            }
        }
        doctorBox.setEnabled(ownDoctorId == null);
        loading = false;
        String filter = ownDoctorId != null ? ownDoctorId : keep;
        hospital.queue(filter).ifOk(this::show);
        updateButtons();
    }

    private void show(QueueSnapshot s) {
        waiting.show(String.valueOf(s.waiting()), "patients in line");
        called.show(String.valueOf(s.called()), "walking to the room");
        inRoom.show(String.valueOf(s.inConsultation()), "with a doctor now");
        average.show(s.averageWaitMinutes() + " min", "of those waiting");
        table.setRows(s.entries());
    }
}
