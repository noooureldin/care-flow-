package com.careflow.service.booking;

import com.careflow.util.Messages;
import com.careflow.model.Doctor;
import com.careflow.model.WorkingSchedule;
import com.careflow.repository.DoctorRepository;
import com.careflow.util.DisplayNames;

import java.util.Optional;

/** The appointment must lie inside the doctor's working hours and start on the slot grid. */
public final class WorkingHoursRule extends BookingRule {

    private final DoctorRepository doctors;

    public WorkingHoursRule(DoctorRepository doctors) {
        this.doctors = doctors;
    }

    @Override
    protected Optional<String> verify(BookingContext c) {
        Doctor doctor = doctors.findById(c.doctorId()).orElseThrow();
        WorkingSchedule schedule = doctor.schedule();
        if (!schedule.covers(c.time(), schedule.slotMinutes())) {
            return Optional.of(Messages.get("working-hours-rule.works-from-to-is-outside", DisplayNames.doctor(doctor.fullName()), schedule.start(), schedule.end(), c.time()));
        }
        if (!schedule.isOnSlotGrid(c.time())) {
            return Optional.of(Messages.get("working-hours-rule.appointments-with-start-every-minutes", DisplayNames.doctor(doctor.fullName()), schedule.slotMinutes(), schedule.start()));
        }
        return Optional.empty();
    }
}
