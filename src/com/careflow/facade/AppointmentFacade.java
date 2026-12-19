package com.careflow.facade;

import com.careflow.dto.AppointmentRequest;
import com.careflow.dto.AppointmentView;
import com.careflow.dto.SlotView;
import com.careflow.model.Appointment;
import com.careflow.service.AppointmentLifecycleService;
import com.careflow.service.BookingService;
import com.careflow.service.ScheduleService;
import com.careflow.service.SlotService;
import com.careflow.util.Result;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

/** The appointments operations: hands each request to the service that owns it. */
final class AppointmentFacade implements AppointmentOperations {

    private final BookingService booking;
    private final AppointmentLifecycleService lifecycle;
    private final ScheduleService schedule;
    private final SlotService slots;

    AppointmentFacade(BookingService booking, AppointmentLifecycleService lifecycle, ScheduleService schedule, SlotService slots) {
        this.booking = booking;
        this.lifecycle = lifecycle;
        this.schedule = schedule;
        this.slots = slots;
    }

    @Override
    public Result<List<SlotView>> slots(String doctorId, LocalDate date) {
        return slots.slotsOf(doctorId, date);
    }

    @Override
    public Result<List<AppointmentView>> appointments(LocalDate from, LocalDate to, String doctorId) {
        return schedule.between(from, to, doctorId);
    }

    @Override
    public Result<Appointment> book(AppointmentRequest request) {
        return booking.book(request);
    }

    @Override
    public Result<Appointment> bookByDepartment(String patientId, String departmentId, LocalDate date,
                                                LocalTime time, String reason) {
        return booking.bookByDepartment(patientId, departmentId, date, time, reason);
    }

    @Override
    public Result<Appointment> reschedule(String appointmentId, LocalDate date, LocalTime time) {
        return lifecycle.reschedule(appointmentId, date, time);
    }

    @Override
    public Result<Appointment> cancelAppointment(String appointmentId) {
        return lifecycle.cancel(appointmentId);
    }

    @Override
    public Result<Appointment> markNoShow(String appointmentId) {
        return lifecycle.markNoShow(appointmentId);
    }
}
