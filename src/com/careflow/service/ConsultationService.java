package com.careflow.service;

import com.careflow.util.Messages;
import com.careflow.dto.ConsultationForm;
import com.careflow.event.EventType;
import com.careflow.model.ActivityKind;
import com.careflow.model.Appointment;
import com.careflow.model.AppointmentStatus;
import com.careflow.model.Consultation;
import com.careflow.model.Doctor;
import com.careflow.model.QueueStatus;
import com.careflow.repository.AppointmentRepository;
import com.careflow.repository.ConsultationRepository;
import com.careflow.repository.DoctorRepository;
import com.careflow.repository.QueueRepository;
import com.careflow.state.AppointmentStates;
import com.careflow.util.DisplayNames;
import com.careflow.util.Result;
import com.careflow.validation.ValidationResult;
import com.careflow.validation.Validator;

import java.time.Clock;
import java.time.LocalDateTime;

/** The visit itself: start it from the queue, record findings, complete it (which also issues the invoice). */
public final class ConsultationService {

    private final ConsultationRepository consultations;
    private final AppointmentRepository appointments;
    private final QueueRepository queue;
    private final DoctorRepository doctors;
    private final InvoiceService invoices;
    private final Validator<ConsultationForm> validator;
    private final ViewAssembler views;
    private final UnitOfWork work;
    private final ActivityLog log;
    private final Clock clock;

    public ConsultationService(ConsultationRepository consultations, AppointmentRepository appointments,
                               QueueRepository queue, DoctorRepository doctors, InvoiceService invoices,
                               Validator<ConsultationForm> validator, ViewAssembler views,
                               UnitOfWork work, ActivityLog log, Clock clock) {
        this.consultations = consultations;
        this.appointments = appointments;
        this.queue = queue;
        this.doctors = doctors;
        this.invoices = invoices;
        this.validator = validator;
        this.views = views;
        this.work = work;
        this.log = log;
        this.clock = clock;
    }

    /** Begins the visit of a patient who has been called. */
    public Result<Consultation> start(String queueEntryId) {
        return work.run(() -> queue.require(queueEntryId, "queue entry").flatMap(entry -> {
            if (entry.status() != QueueStatus.CALLED) {
                return Result.fail(Messages.get("consultation-service.call-the-patient-first-this", entry.status().label().toLowerCase()));
            }
            if (consultations.findOpenForDoctor(entry.doctorId()).isPresent()) {
                return Result.fail(Messages.get("consultation-service.finish-the-open-consultation-before"));
            }
            Appointment appointment = appointments.findById(entry.appointmentId()).orElseThrow();
            Result<AppointmentStatus> next = AppointmentStates.of(appointment.status()).startConsultation();
            if (next.isFailure()) {
                return next.failureAs();
            }
            Consultation consultation = new Consultation(consultations.nextId(), appointment.id(), appointment.patientId(),
                    appointment.doctorId(), LocalDateTime.now(clock), null, "", null, "", "", null, null);
            consultations.save(consultation);
            appointments.save(appointment.withStatus(next.get()));
            queue.save(entry.withStatus(QueueStatus.IN_CONSULTATION));
            log.record(ActivityKind.CONSULTATION, "Consultation started: " + views.patientName(appointment.patientId())
                    + " with " + views.doctorName(appointment.doctorId()));
            return Result.ok(consultation);
        }), EventType.CONSULTATIONS, EventType.QUEUE, EventType.APPOINTMENTS);
    }

    public Result<Consultation> saveRecord(String consultationId, ConsultationForm form) {
        ValidationResult check = validator.validate(form);
        if (!check.isValid()) {
            return check.toFailure();
        }
        return work.run(() -> consultations.require(consultationId, "consultation").flatMap(consultation -> {
            if (consultation.isCompleted()) {
                return Result.fail(Messages.get("consultation-service.this-consultation-is-completed-and"));
            }
            Consultation updated = consultation.withRecord(DisplayNames.clean(form.symptoms()),
                    VitalSignsParser.parse(form.vitals()), DisplayNames.clean(form.diagnosis()), form.notes() == null ? "" : form.notes().trim());
            consultations.save(updated);
            return Result.ok(updated);
        }), EventType.CONSULTATIONS);
    }

    /** Completes the visit: needs a diagnosis, closes the appointment and queue entry, and issues the invoice. */
    public Result<Consultation> complete(String consultationId) {
        return work.run(() -> consultations.require(consultationId, "consultation").flatMap(consultation -> {
            if (consultation.isCompleted()) {
                return Result.fail(Messages.get("consultation-service.this-consultation-is-already-completed"));
            }
            if (consultation.diagnosis().isBlank()) {
                return Result.fail(Messages.get("consultation-service.record-a-diagnosis-before-completing"));
            }
            Appointment appointment = appointments.findById(consultation.appointmentId()).orElseThrow();
            Result<AppointmentStatus> next = AppointmentStates.of(appointment.status()).complete();
            if (next.isFailure()) {
                return next.failureAs();
            }
            Doctor doctor = doctors.findById(consultation.doctorId()).orElseThrow();
            Consultation completed = consultation.completedAt(LocalDateTime.now(clock));
            consultations.save(completed);
            appointments.save(appointment.withStatus(next.get()));
            queue.findByAppointment(appointment.id())
                    .ifPresent(e -> queue.save(e.withStatus(QueueStatus.COMPLETED)));
            invoices.createForVisit(completed, doctor);
            log.record(ActivityKind.CONSULTATION, "Consultation completed: " + views.patientName(completed.patientId()));
            return Result.ok(completed);
        }), EventType.CONSULTATIONS, EventType.QUEUE, EventType.APPOINTMENTS, EventType.BILLING, EventType.PHARMACY);
    }
}
