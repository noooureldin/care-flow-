package com.careflow.service;

import com.careflow.dto.AppointmentView;
import com.careflow.dto.SlotView;
import com.careflow.model.Appointment;
import com.careflow.repository.AppointmentRepository;
import com.careflow.repository.DoctorRepository;
import com.careflow.util.Result;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

/** Shows a doctor's day as a list of free and occupied slots. */
public final class SlotService {

    private final DoctorRepository doctors;
    private final AppointmentRepository appointments;
    private final ViewAssembler views;
    private final Clock clock;

    public SlotService(DoctorRepository doctors, AppointmentRepository appointments, ViewAssembler views, Clock clock) {
        this.doctors = doctors;
        this.appointments = appointments;
        this.views = views;
        this.clock = clock;
    }

    /** Empty list when the doctor does not work on that day. */
    public Result<List<SlotView>> slotsOf(String doctorId, LocalDate date) {
        return doctors.require(doctorId, "doctor").flatMap(doctor -> {
            List<SlotView> slots = new ArrayList<>();
            if (!doctor.schedule().worksOn(date)) {
                return Result.ok(slots);
            }
            List<Appointment> taken = appointments.findOccupying(doctorId, date);
            LocalDateTime now = LocalDateTime.now(clock);
            int length = doctor.schedule().slotMinutes();
            for (LocalTime start : doctor.schedule().slotStarts()) {
                LocalTime end = start.plusMinutes(length);
                Appointment occupant = taken.stream().filter(a -> a.overlaps(start, end)).findFirst().orElse(null);
                AppointmentView view = occupant == null ? null : views.appointment(occupant);
                slots.add(new SlotView(start, end, occupant == null, LocalDateTime.of(date, start).isBefore(now), view));
            }
            return Result.ok(slots);
        });
    }
}
