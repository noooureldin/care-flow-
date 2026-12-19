package com.careflow.service;

import com.careflow.util.Messages;
import com.careflow.event.EventType;
import com.careflow.model.ActivityKind;
import com.careflow.model.Appointment;
import com.careflow.model.Priority;
import com.careflow.model.QueueEntry;
import com.careflow.model.QueueStatus;
import com.careflow.queue.QueueOrdering;
import com.careflow.repository.AppointmentRepository;
import com.careflow.repository.DoctorRepository;
import com.careflow.repository.QueueRepository;
import com.careflow.state.AppointmentStates;
import com.careflow.util.DisplayNames;
import com.careflow.util.Result;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.function.IntSupplier;
import java.util.function.Supplier;

/** The doctor's side of the queue: call the next patient, handle patients who do not respond, change priority. */
public final class QueueCallService {

    private final QueueRepository queue;
    private final AppointmentRepository appointments;
    private final DoctorRepository doctors;
    private final Supplier<QueueOrdering> ordering;
    private final IntSupplier maxMissedCalls;
    private final ViewAssembler views;
    private final UnitOfWork work;
    private final ActivityLog log;
    private final Clock clock;

    public QueueCallService(QueueRepository queue, AppointmentRepository appointments, DoctorRepository doctors,
                            Supplier<QueueOrdering> ordering, IntSupplier maxMissedCalls, ViewAssembler views,
                            UnitOfWork work, ActivityLog log, Clock clock) {
        this.queue = queue;
        this.appointments = appointments;
        this.doctors = doctors;
        this.ordering = ordering;
        this.maxMissedCalls = maxMissedCalls;
        this.views = views;
        this.work = work;
        this.log = log;
        this.clock = clock;
    }

    public Result<QueueEntry> callNext(String doctorId) {
        return work.run(() -> doctors.require(doctorId, "doctor").flatMap(doctor -> {
            if (queue.findActiveForDoctor(doctorId, QueueStatus.CALLED).isPresent()) {
                return Result.fail(Messages.get("queue-call-service.a-patient-has-already-been"));
            }
            if (queue.findActiveForDoctor(doctorId, QueueStatus.IN_CONSULTATION).isPresent()) {
                return Result.fail(Messages.get("queue-call-service.complete-the-current-consultation-before"));
            }
            LocalDateTime now = LocalDateTime.now(clock);
            List<QueueEntry> waiting = queue.find(e -> e.doctorId().equals(doctorId)
                    && e.status() == QueueStatus.WAITING
                    && e.queuedAt().toLocalDate().equals(LocalDate.now(clock)));
            if (waiting.isEmpty()) {
                return Result.fail(Messages.get("queue-call-service.no-patients-are-waiting-for", DisplayNames.doctor(doctor.fullName())));
            }
            waiting.sort(ordering.get().comparator(now));
            QueueEntry called = waiting.get(0).called(now);
            queue.save(called);
            log.record(ActivityKind.QUEUE, "Called " + called.token() + " - " + views.patientName(called.patientId())
                    + " to " + DisplayNames.doctor(doctor.fullName()));
            return Result.ok(called);
        }), EventType.QUEUE);
    }

    /**
     * The called patient did not come. Until the allowed number of missed calls is reached the patient goes back
     * to the end of the line for their priority; after that the appointment is marked as a no-show.
     */
    public Result<QueueEntry> reportNoResponse(String queueEntryId) {
        return work.run(() -> queue.require(queueEntryId, "queue entry").flatMap(entry -> {
            if (entry.status() != QueueStatus.CALLED) {
                return Result.fail(Messages.get("queue-call-service.only-a-patient-who-has"));
            }
            QueueEntry updated;
            if (entry.missedCalls() + 1 >= maxMissedCalls.getAsInt()) {
                updated = entry.missed();
                Appointment appointment = appointments.findById(entry.appointmentId()).orElseThrow();
                AppointmentStates.of(appointment.status()).markNoShow()
                        .map(appointment::withStatus)
                        .ifOk(appointments::save);
                log.record(ActivityKind.QUEUE, views.patientName(entry.patientId()) + " did not respond; marked as no-show");
            } else {
                updated = entry.requeued(LocalDateTime.now(clock));
                log.record(ActivityKind.QUEUE, views.patientName(entry.patientId()) + " did not respond; returned to the queue");
            }
            queue.save(updated);
            return Result.ok(updated);
        }), EventType.QUEUE, EventType.APPOINTMENTS);
    }

    public Result<QueueEntry> changePriority(String queueEntryId, Priority priority) {
        if (priority == null) {
            return Result.fail(Messages.get("queue-call-service.choose-a-priority"));
        }
        return work.run(() -> queue.require(queueEntryId, "queue entry").flatMap(entry -> {
            if (entry.status() != QueueStatus.WAITING) {
                return Result.fail(Messages.get("queue-call-service.priority-can-only-be-changed"));
            }
            QueueEntry updated = entry.withPriority(priority);
            queue.save(updated);
            log.record(ActivityKind.QUEUE, "Priority of " + views.patientName(entry.patientId()) + " set to " + priority.label());
            return Result.ok(updated);
        }), EventType.QUEUE);
    }
}
