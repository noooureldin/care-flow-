package com.careflow.gui.screens;

import com.careflow.util.Messages;
import com.careflow.dto.AppointmentRequest;
import com.careflow.facade.AppointmentOperations;
import com.careflow.facade.PatientOperations;
import com.careflow.facade.StaffOperations;
import com.careflow.gui.components.Fields;
import com.careflow.gui.components.FormDialog;
import com.careflow.gui.components.SlotPicker;
import com.careflow.gui.support.SimpleDocumentListener;
import com.careflow.gui.support.UiResults;
import com.careflow.model.Appointment;
import com.careflow.model.Doctor;
import com.careflow.model.Patient;
import com.careflow.util.DisplayNames;
import com.careflow.util.Result;

import javax.swing.JComboBox;
import javax.swing.JTextField;
import java.awt.Component;
import java.awt.Dimension;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

/** Book an appointment: find the patient, pick a doctor, then a free slot. */
final class BookingDialog {

    private BookingDialog() {
    }

    static <H extends AppointmentOperations & StaffOperations & PatientOperations> boolean open(Component parent, H hospital, String doctorId, LocalDate date, LocalTime time) {
        List<Doctor> doctors = hospital.doctors(null, false).orElse(List.of());
        JTextField find = Fields.text(20);
        JComboBox<Patient> patient = Fields.combo(hospital.searchPatients("", false).orElse(List.of()),
                p -> p.fullName() + "  (" + p.id() + ")");
        find.getDocument().addDocumentListener((SimpleDocumentListener) () -> {
            patient.removeAllItems();
            hospital.searchPatients(find.getText(), false).orElse(List.of()).forEach(patient::addItem);
        });
        JComboBox<Doctor> doctor = Fields.combo(doctors, d -> DisplayNames.doctor(d.fullName()) + " - " + d.specialty());
        doctors.stream().filter(d -> d.id().equals(doctorId)).findFirst().ifPresent(doctor::setSelectedItem);
        SlotPicker slots = new SlotPicker(hospital, date == null ? LocalDate.now() : date);
        if (doctor.getSelectedItem() != null) {
            slots.setDoctor(((Doctor) doctor.getSelectedItem()).id());
            slots.select(time);
        }
        doctor.addActionListener(e -> slots.setDoctor(doctor.getSelectedItem() == null ? null : ((Doctor) doctor.getSelectedItem()).id()));
        JTextField reason = Fields.text(20);

        Fields.Form form = new Fields.Form()
                .add("Find patient (name, phone or ID)", find)
                .add("Patient", patient)
                .add("Doctor", doctor)
                .add("When", slots)
                .add("Reason for visit (optional)", reason);
        form.setPreferredSize(new Dimension(500, 380));

        return FormDialog.show(parent, "Book appointment", "Book", form, () -> {
            if (slots.isDateMalformed()) {
                return Result.fail(Messages.get("appointment-actions-dialog.the-date-must-be-written"));
            }
            Patient p = (Patient) patient.getSelectedItem();
            Doctor d = (Doctor) doctor.getSelectedItem();
            AppointmentRequest request = new AppointmentRequest(p == null ? null : p.id(), d == null ? null : d.id(),
                    slots.date().orElse(null), slots.time(), reason.getText());
            Result<Appointment> result = hospital.book(request);
            if (result.isOk()) {
                UiResults.report(parent, result, Messages.get("booking-dialog.appointment-booked", result.get().id()));
            }
            return result;
        });
    }
}
