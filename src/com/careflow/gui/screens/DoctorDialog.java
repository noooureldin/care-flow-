package com.careflow.gui.screens;

import com.careflow.util.Messages;
import com.careflow.dto.DoctorForm;
import com.careflow.facade.StaffOperations;
import com.careflow.gui.components.Fields;
import com.careflow.gui.components.FormDialog;
import com.careflow.gui.support.Inputs;
import com.careflow.gui.support.UiResults;
import com.careflow.model.Department;
import com.careflow.model.Doctor;
import com.careflow.util.Result;

import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JPanel;
import javax.swing.JTextField;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.time.DayOfWeek;
import java.time.format.TextStyle;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/** Add or edit a doctor with working days, hours and slot length. */
final class DoctorDialog {

    private DoctorDialog() {
    }

    static boolean open(Component parent, StaffOperations hospital, Optional<Doctor> existing) {
        Doctor d = existing.orElse(null);
        java.util.List<Department> departments = hospital.departments(false).orElse(java.util.List.of());
        JTextField name = Fields.text(20);
        JTextField specialty = Fields.text(10);
        JComboBox<Department> department = Fields.combo(departments, Department::name);
        JTextField start = Fields.text(6);
        JTextField end = Fields.text(6);
        JTextField slot = Fields.text(6);
        JTextField fee = Fields.text(8);
        Map<DayOfWeek, JCheckBox> days = new EnumMap<>(DayOfWeek.class);
        JPanel dayRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        dayRow.setOpaque(false);
        for (DayOfWeek day : DayOfWeek.values()) {
            JCheckBox box = new JCheckBox(day.getDisplayName(TextStyle.SHORT, Locale.ENGLISH));
            box.setOpaque(false);
            days.put(day, box);
            dayRow.add(box);
        }
        if (d == null) {
            start.setText("09:00");
            end.setText("17:00");
            slot.setText("30");
            fee.setText("300");
            for (DayOfWeek day : EnumSet.range(DayOfWeek.MONDAY, DayOfWeek.FRIDAY)) {
                days.get(day).setSelected(true);
            }
        } else {
            name.setText(com.careflow.util.DisplayNames.stripDoctorTitle(d.fullName()));
            specialty.setText(d.specialty());
            departments.stream().filter(x -> x.id().equals(d.departmentId())).findFirst().ifPresent(department::setSelectedItem);
            start.setText(d.schedule().start().toString());
            end.setText(d.schedule().end().toString());
            slot.setText(String.valueOf(d.schedule().slotMinutes()));
            fee.setText(d.fee().toPlainString());
            d.schedule().days().forEach(day -> days.get(day).setSelected(true));
        }
        Fields.Form form = new Fields.Form()
                .addPair("Full name", name, "Specialty", specialty)
                .add("Department", department)
                .add("Working days", dayRow)
                .addPair("Starts (HH:mm)", start, "Ends (HH:mm)", end)
                .addPair("Appointment length (minutes)", slot, "Consultation fee", fee);
        form.setPreferredSize(new Dimension(500, 360));

        return FormDialog.show(parent, d == null ? "Add doctor" : "Edit doctor", d == null ? "Add" : "Save", form, () -> {
            Inputs in = new Inputs();
            Set<DayOfWeek> chosen = EnumSet.noneOf(DayOfWeek.class);
            days.forEach((day, box) -> {
                if (box.isSelected()) {
                    chosen.add(day);
                }
            });
            DoctorForm data = new DoctorForm(name.getText(), specialty.getText(),
                    department.getSelectedItem() == null ? null : ((Department) department.getSelectedItem()).id(),
                    chosen, in.time("Start time", start.getText()), in.time("End time", end.getText()),
                    in.integer("Appointment length", slot.getText()), in.decimal("Consultation fee", fee.getText()));
            if (in.hasProblems()) {
                return Result.fail(in.problems());
            }
            Result<Doctor> result = d == null ? hospital.addDoctor(data) : hospital.updateDoctor(d.id(), data);
            if (result.isOk()) {
                UiResults.report(parent, result, d == null ? Messages.get("doctor-dialog.doctor-added") : Messages.get("doctor-dialog.doctor-updated"));
            }
            return result;
        });
    }
}
