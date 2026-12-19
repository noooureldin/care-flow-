package com.careflow.service;

import com.careflow.util.Messages;
import com.careflow.event.EventType;
import com.careflow.model.ActivityKind;
import com.careflow.model.Appointment;
import com.careflow.model.AppointmentStatus;
import com.careflow.model.QueueStatus;
import com.careflow.repository.AppointmentRepository;
import com.careflow.repository.QueueRepository;
import com.careflow.service.booking.BookingContext;
import com.careflow.service.booking.BookingRule;
import com.careflow.state.AppointmentState;
import com.careflow.state.AppointmentStates;
import com.careflow.util.Result;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Optional;
import java.util.function.Function;

/**
 * Moves an existing appointment through its lifecycle. The allowed moves are
 * decided by the state objects; this class only applies the outcome and keeps
 * the queue in step.
 */
public final class AppointmentLifecycleService {

    private final AppointmentRepository appointments;
    private final QueueRepository queue;
    private final BookingRule rules;
    private final ViewAssembler views;
    private final UnitOfWork work;
    private final ActivityLog log;

    public AppointmentLifecycleService(AppointmentRepository appointments, QueueRepository queue, BookingRule rules,
                                       ViewAssembler views, UnitOfWork work, ActivityLog log) {
        this.appointments = appointments;
        this.queue = queue;
        this.rules = rules;
        this.views = views;
        this.work = work;
        this.log = log;
    }

    public Result<Appointment> cancel(String appointmentId) {
        return transition(appointmentId, AppointmentState::cancel, "Appointment cancelled");
    }

    public Result<Appointment> markNoShow(String appointmentId) {
        return transition(appointmentId, AppointmentState::markNoShow, "Marked as no-show");
    }

    public Result<Appointment> reschedule(String appointmentId, LocalDate newDate, LocalTime newTime) {
        if (newDate == null || newTime == null) {
            return Result.fail(Messages.get("appointment-lifecycle-service.choose-the-new-date-and"));
        }
        return work.run(() -> appointments.require(appointmentId, "appointment").flatMap(appointment -> {
            if (!AppointmentStates.of(appointment.status()).canReschedule()) {
                return Result.fail(Messages.get("appointment-lifecycle-service.only-appointments-that-are-still", appointment.status().label().toLowerCase()));
            }
            Optional<String> problem = rules.check(new BookingContext(
                    appointment.patientId(), appointment.doctorId(), newDate, newTime, appointment.id()));
            if (problem.isPresent()) {
                return Result.fail(problem.get());
            }
            Appointment moved = appointment.withSlot(newDate, newTime);
            appointments.save(moved);
            log.record(ActivityKind.APPOINTMENT, "Appointment rescheduled: " + views.patientName(moved.patientId())
                    + " to " + newDate + " at " + newTime);
            return Result.ok(moved);
        }), EventType.APPOINTMENTS);
    }

    private Result<Appointment> transition(String appointmentId,
                                           Function<AppointmentState, Result<AppointmentStatus>> action,
                                           String logText) {
        return work.run(() -> appointments.require(appointmentId, "appointment").flatMap(appointment -> {
            Result<AppointmentStatus> next = action.apply(AppointmentStates.of(appointment.status()));
            if (next.isFailure()) {
                return next.failureAs();
            }
            Appointment updated = appointment.withStatus(next.get());
            appointments.save(updated);
            queue.findByAppointment(appointmentId)
                    .filter(e -> e.status() == QueueStatus.WAITING || e.status() == QueueStatus.CALLED)
                    .ifPresent(e -> queue.save(e.withStatus(QueueStatus.MISSED)));
            log.record(ActivityKind.APPOINTMENT, logText + ": " + views.patientName(updated.patientId())
                    + " (" + updated.date() + " " + updated.startTime() + ")");
            return Result.ok(updated);
        }), EventType.APPOINTMENTS, EventType.QUEUE);
    }
}
