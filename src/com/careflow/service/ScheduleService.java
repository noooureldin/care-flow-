package com.careflow.service;

import com.careflow.util.Messages;
import com.careflow.dto.AppointmentView;
import com.careflow.model.Appointment;
import com.careflow.repository.AppointmentRepository;
import com.careflow.util.Result;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/** Read-only views of the appointment book: a day, a week, or one doctor's schedule. */
public final class ScheduleService {

    private final AppointmentRepository appointments;
    private final ViewAssembler views;

    public ScheduleService(AppointmentRepository appointments, ViewAssembler views) {
        this.appointments = appointments;
        this.views = views;
    }

    /** @param doctorId limit to one doctor, or null for all doctors */
    public Result<List<AppointmentView>> between(LocalDate from, LocalDate to, String doctorId) {
        if (from == null || to == null) {
            return Result.fail(Messages.get("schedule-service.choose-a-start-and-end"));
        }
        if (to.isBefore(from)) {
            return Result.fail(Messages.get("report-service.the-end-date-cannot-be"));
        }
        List<Appointment> found = appointments.findBetween(from, to);
        if (doctorId != null) {
            found.removeIf(a -> !a.doctorId().equals(doctorId));
        }
        return Result.ok(views.appointments(found));
    }

    public Optional<AppointmentView> find(String appointmentId) {
        return appointments.findById(appointmentId).map(views::appointment);
    }
}
