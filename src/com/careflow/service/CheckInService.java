package com.careflow.service;

import com.careflow.util.Messages;
import com.careflow.event.EventType;
import com.careflow.model.ActivityKind;
import com.careflow.model.AppointmentStatus;
import com.careflow.model.Patient;
import com.careflow.model.Priority;
import com.careflow.model.QueueEntry;
import com.careflow.model.QueueStatus;
import com.careflow.queue.QueuePriorityPolicy;
import com.careflow.repository.AppointmentRepository;
import com.careflow.repository.PatientRepository;
import com.careflow.repository.QueueRepository;
import com.careflow.state.AppointmentStates;
import com.careflow.util.Result;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.function.Supplier;

/** Registers a patient's arrival: the appointment becomes CHECKED_IN and a queue token is issued. */
public final class CheckInService {

    private final AppointmentRepository appointments;
    private final PatientRepository patients;
    private final QueueRepository queue;
    private final TokenGenerator tokens;
    private final Supplier<QueuePriorityPolicy> policy;
    private final ViewAssembler views;
    private final UnitOfWork work;
    private final ActivityLog log;
    private final Clock clock;

    public CheckInService(AppointmentRepository appointments, PatientRepository patients, QueueRepository queue,
                          TokenGenerator tokens, Supplier<QueuePriorityPolicy> policy, ViewAssembler views,
                          UnitOfWork work, ActivityLog log, Clock clock) {
        this.appointments = appointments;
        this.patients = patients;
        this.queue = queue;
        this.tokens = tokens;
        this.policy = policy;
        this.views = views;
        this.work = work;
        this.log = log;
        this.clock = clock;
    }

    /** @param requestedPriority priority chosen by the receptionist, or null to apply the hospital rule */
    public Result<QueueEntry> checkIn(String appointmentId, Priority requestedPriority) {
        return work.run(() -> appointments.require(appointmentId, "appointment").flatMap(appointment -> {
            LocalDate today = LocalDate.now(clock);
            if (!appointment.date().equals(today) && appointment.status() == AppointmentStatus.BOOKED) {
                return Result.fail(Messages.get("check-in-service.only-today-s-appointments-can", appointment.date()));
            }
            Result<AppointmentStatus> next = AppointmentStates.of(appointment.status()).checkIn();
            if (next.isFailure()) {
                return next.failureAs();
            }
            Patient patient = patients.findById(appointment.patientId()).orElseThrow();
            Priority priority = requestedPriority != null ? requestedPriority : policy.get().defaultFor(patient, today);
            QueueEntry entry = new QueueEntry(queue.nextId(), appointment.id(), appointment.patientId(),
                    appointment.doctorId(), tokens.nextFor(today), priority, LocalDateTime.now(clock),
                    QueueStatus.WAITING, null, 0);
            queue.save(entry);
            appointments.save(appointment.withStatus(next.get()));
            log.record(ActivityKind.QUEUE, "Patient checked in: " + patient.fullName() + " (" + entry.token() + ")");
            return Result.ok(entry);
        }), EventType.QUEUE, EventType.APPOINTMENTS);
    }
}
