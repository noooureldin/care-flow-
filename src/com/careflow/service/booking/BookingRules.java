package com.careflow.service.booking;

import com.careflow.repository.AppointmentRepository;
import com.careflow.repository.DoctorRepository;
import com.careflow.repository.PatientRepository;

import java.time.Clock;
import java.util.function.IntSupplier;

/** Assembles the standard booking checks in the order they should run. */
public final class BookingRules {

    private BookingRules() {
    }

    /** @return the first rule of the chain */
    public static BookingRule standard(PatientRepository patients, DoctorRepository doctors,
                                       AppointmentRepository appointments, Clock clock, IntSupplier horizonDays) {
        BookingRule first = new PatientExistsRule(patients);
        first.then(new PatientActiveRule(patients))
                .then(new DoctorAvailableRule(doctors))
                .then(new WorkingDayRule(doctors))
                .then(new WorkingHoursRule(doctors))
                .then(new NotInPastRule(clock))
                .then(new BookingHorizonRule(clock, horizonDays))
                .then(new SlotFreeRule(appointments, doctors))
                .then(new PatientFreeRule(appointments, doctors));
        return first;
    }
}
