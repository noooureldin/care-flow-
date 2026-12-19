package com.careflow.service.booking;

import com.careflow.util.Messages;
import com.careflow.model.Appointment;
import com.careflow.model.Doctor;
import com.careflow.repository.AppointmentRepository;
import com.careflow.repository.DoctorRepository;

import java.time.LocalTime;
import java.util.Optional;

/** No other active appointment of the same doctor may overlap the requested slot. */
public final class SlotFreeRule extends BookingRule {

    private final AppointmentRepository appointments;
    private final DoctorRepository doctors;

    public SlotFreeRule(AppointmentRepository appointments, DoctorRepository doctors) {
        this.appointments = appointments;
        this.doctors = doctors;
    }

    @Override
    protected Optional<String> verify(BookingContext c) {
        Doctor doctor = doctors.findById(c.doctorId()).orElseThrow();
        LocalTime end = c.time().plusMinutes(doctor.schedule().slotMinutes());
        boolean taken = appointments.findOccupying(c.doctorId(), c.date()).stream()
                .filter(a -> !a.id().equals(c.ignoreAppointmentId()))
                .anyMatch((Appointment a) -> a.overlaps(c.time(), end));
        return taken ? Optional.of(Messages.get("slot-free-rule.that-time-slot-is-already")) : Optional.empty();
    }
}
