package com.careflow.service.booking;

import com.careflow.util.Messages;
import com.careflow.model.Doctor;
import com.careflow.repository.DoctorRepository;
import com.careflow.util.DisplayNames;

import java.time.format.TextStyle;
import java.util.Locale;
import java.util.Optional;

public final class WorkingDayRule extends BookingRule {

    private final DoctorRepository doctors;

    public WorkingDayRule(DoctorRepository doctors) {
        this.doctors = doctors;
    }

    @Override
    protected Optional<String> verify(BookingContext c) {
        Doctor doctor = doctors.findById(c.doctorId()).orElseThrow();
        if (doctor.schedule().worksOn(c.date())) {
            return Optional.empty();
        }
        String day = c.date().getDayOfWeek().getDisplayName(TextStyle.FULL, Locale.ENGLISH);
        return Optional.of(Messages.get("working-day-rule.does-not-work-on-s", DisplayNames.doctor(doctor.fullName()), day));
    }
}
