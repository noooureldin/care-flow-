package com.careflow.service.booking;

import com.careflow.util.Messages;
import com.careflow.model.Appointment;
import com.careflow.model.Doctor;
import com.careflow.repository.AppointmentRepository;
import com.careflow.repository.DoctorRepository;
import com.careflow.util.DisplayNames;

import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

/** A patient cannot be in two places at once: no overlapping appointment with any other doctor. */
public final class PatientFreeRule extends BookingRule {

    private final AppointmentRepository appointments;
    private final DoctorRepository doctors;

    public PatientFreeRule(AppointmentRepository appointments, DoctorRepository doctors) {
        this.appointments = appointments;
        this.doctors = doctors;
    }

    @Override
    protected Optional<String> verify(BookingContext c) {
        Doctor doctor = doctors.findById(c.doctorId()).orElseThrow();
        LocalTime end = c.time().plusMinutes(doctor.schedule().slotMinutes());
        List<Appointment> clashes = appointments.find(a -> a.patientId().equals(c.patientId())
                && a.date().equals(c.date())
                && a.status().occupiesSlot()
                && !a.id().equals(c.ignoreAppointmentId())
                && a.overlaps(c.time(), end));
        if (clashes.isEmpty()) {
            return Optional.empty();
        }
        String other = doctors.findById(clashes.get(0).doctorId())
                .map(d -> DisplayNames.doctor(d.fullName())).orElse("another doctor");
        return Optional.of(Messages.get("patient-free-rule.the-patient-already-has-an", other, clashes.get(0).startTime()));
    }
}
