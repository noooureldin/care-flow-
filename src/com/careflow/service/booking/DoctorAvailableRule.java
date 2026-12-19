package com.careflow.service.booking;

import com.careflow.util.Messages;
import com.careflow.model.Doctor;
import com.careflow.repository.DoctorRepository;
import com.careflow.util.DisplayNames;

import java.util.Optional;

/** The doctor must exist and be active. */
public final class DoctorAvailableRule extends BookingRule {

    private final DoctorRepository doctors;

    public DoctorAvailableRule(DoctorRepository doctors) {
        this.doctors = doctors;
    }

    @Override
    protected Optional<String> verify(BookingContext c) {
        Optional<Doctor> doctor = doctors.findById(c.doctorId());
        if (doctor.isEmpty()) {
            return Optional.of(Messages.get("doctor-available-rule.the-doctor-does-not-exist"));
        }
        if (!doctor.get().active()) {
            return Optional.of(Messages.get("doctor-available-rule.is-inactive-and-cannot-take", DisplayNames.doctor(doctor.get().fullName())));
        }
        return Optional.empty();
    }
}
