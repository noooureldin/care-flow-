package com.careflow.gui.screens;

import com.careflow.util.Messages;
import com.careflow.dto.AppointmentView;
import com.careflow.facade.AppointmentOperations;
import com.careflow.facade.QueueOperations;
import com.careflow.facade.SessionOperations;
import com.careflow.gui.components.AppButton;
import com.careflow.gui.components.Badge;
import com.careflow.gui.components.Fields;
import com.careflow.gui.components.FormDialog;
import com.careflow.gui.components.SlotPicker;
import com.careflow.gui.support.Formats;
import com.careflow.gui.support.UiResults;
import com.careflow.gui.theme.Theme;
import com.careflow.model.AppointmentStatus;
import com.careflow.model.Priority;
import com.careflow.security.Permission;
import com.careflow.util.Result;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.Window;

/** What can be done with one appointment: check in, reschedule, cancel or mark as no-show. */
final class AppointmentActionsDialog {

    private AppointmentActionsDialog() {
    }

    /** @return true if something changed */
    static <H extends SessionOperations & AppointmentOperations & QueueOperations> boolean open(Component parent, H hospital, AppointmentView view) {
        Window owner = SwingUtilities.getWindowAncestor(parent);
        JDialog dialog = new JDialog(owner, "Appointment " + view.appointment().id(), JDialog.ModalityType.APPLICATION_MODAL);
        boolean[] changed = {false};

        JPanel root = new JPanel(new BorderLayout(0, 14));
        root.setBackground(Theme.SURFACE);
        root.setBorder(BorderFactory.createEmptyBorder(20, 24, 18, 24));

        JPanel info = new JPanel();
        info.setOpaque(false);
        info.setLayout(new BoxLayout(info, BoxLayout.Y_AXIS));
        JLabel patient = Fields.heading(view.patientName());
        patient.setAlignmentX(0f);
        JLabel line = Fields.muted(view.doctorName() + "  ·  " + Formats.date(view.appointment().date()) + " at "
                + Formats.time(view.appointment().startTime()));
        line.setAlignmentX(0f);
        Badge badge = new Badge(view.appointment().status().label(), Formats.tone(view.appointment().status()));
        badge.setAlignmentX(0f);
        JLabel reason = Fields.muted(view.appointment().reason().isBlank() ? "No reason given" : "Reason: " + view.appointment().reason());
        reason.setAlignmentX(0f);
        info.add(patient);
        info.add(Box.createVerticalStrut(4));
        info.add(line);
        info.add(Box.createVerticalStrut(4));
        info.add(reason);
        info.add(Box.createVerticalStrut(10));
        info.add(badge);
        root.add(info, BorderLayout.NORTH);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 8));
        actions.setOpaque(false);
        AppointmentStatus status = view.appointment().status();
        boolean manage = hospital.can(Permission.APPOINTMENT_MANAGE);
        boolean queue = hospital.can(Permission.QUEUE_MANAGE);
        JComboBox<Priority> priority = Fields.combo(java.util.List.of(Priority.values()), Priority::label);
        priority.setSelectedItem(Priority.NORMAL);

        if (queue && status == AppointmentStatus.BOOKED) {
            actions.add(priority);
            AppButton checkIn = AppButton.primary("Check in");
            checkIn.addActionListener(e -> run(dialog, changed, hospital.checkIn(view.appointment().id(), (Priority) priority.getSelectedItem()),
                    "Checked in to the queue"));
            actions.add(checkIn);
        }
        if (manage && status == AppointmentStatus.BOOKED) {
            AppButton reschedule = AppButton.secondary("Reschedule");
            reschedule.addActionListener(e -> {
                if (reschedule(dialog, hospital, view)) {
                    changed[0] = true;
                    dialog.dispose();
                }
            });
            AppButton noShow = AppButton.secondary("Mark no-show");
            noShow.addActionListener(e -> run(dialog, changed, hospital.markNoShow(view.appointment().id()), "Marked as no-show"));
            actions.add(reschedule);
            actions.add(noShow);
        }
        if (manage && (status == AppointmentStatus.BOOKED || status == AppointmentStatus.CHECKED_IN)) {
            AppButton cancel = AppButton.danger("Cancel appointment");
            cancel.addActionListener(e -> {
                if (FormDialog.confirm(dialog, "Cancel appointment", "Cancel the appointment of <b>" + view.patientName()
                        + "</b>? The slot becomes free again.", "Cancel appointment")) {
                    run(dialog, changed, hospital.cancelAppointment(view.appointment().id()), "Appointment cancelled");
                }
            });
            actions.add(cancel);
        }
        if (actions.getComponentCount() == 0) {
            actions.add(Fields.muted("No actions are available for this appointment."));
        }
        root.add(actions, BorderLayout.CENTER);

        AppButton close = AppButton.secondary("Close");
        close.addActionListener(e -> dialog.dispose());
        JPanel south = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        south.setOpaque(false);
        south.add(close);
        root.add(south, BorderLayout.SOUTH);

        dialog.setContentPane(root);
        dialog.pack();
        dialog.setMinimumSize(new java.awt.Dimension(460, 0));
        dialog.setLocationRelativeTo(owner);
        dialog.setVisible(true);
        return changed[0];
    }

    private static void run(JDialog dialog, boolean[] changed, Result<?> result, String message) {
        if (UiResults.report(dialog, result, message)) {
            changed[0] = true;
            dialog.dispose();
        }
    }

    private static boolean reschedule(Component parent, AppointmentOperations hospital, AppointmentView view) {
        SlotPicker picker = new SlotPicker(hospital, view.appointment().date());
        picker.setDoctor(view.appointment().doctorId());
        Fields.Form form = new Fields.Form().add("New date and time", picker);
        form.setPreferredSize(new java.awt.Dimension(420, 90));
        return FormDialog.show(parent, "Reschedule appointment", "Reschedule", form, () -> {
            if (picker.isDateMalformed()) {
                return Result.fail(Messages.get("appointment-actions-dialog.the-date-must-be-written"));
            }
            Result<?> result = hospital.reschedule(view.appointment().id(), picker.date().orElse(null), picker.time());
            if (result.isOk()) {
                UiResults.report(parent, result, Messages.get("appointment-actions-dialog.appointment-rescheduled"));
            }
            return result;
        });
    }
}
