package com.careflow.service;

import com.careflow.util.Messages;
import com.careflow.dto.AppointmentRequest;
import com.careflow.event.EventType;
import com.careflow.model.ActivityKind;
import com.careflow.model.Appointment;
import com.careflow.model.AppointmentStatus;
import com.careflow.model.Doctor;
import com.careflow.repository.AppointmentRepository;
import com.careflow.repository.DoctorRepository;
import com.careflow.service.booking.BookingContext;
import com.careflow.service.booking.BookingRule;
import com.careflow.util.DisplayNames;
import com.careflow.util.Result;
import com.careflow.validation.ValidationResult;
import com.careflow.validation.Validator;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/** Creates appointments. All "can this slot be booked?" decisions are delegated to the rule chain. */
public final class BookingService {

    private final AppointmentRepository appointments;
    private final DoctorRepository doctors;
    private final BookingRule rules;
    private final Validator<AppointmentRequest> validator;
    private final ViewAssembler views;
    private final UnitOfWork work;
    private final ActivityLog log;
    private final Clock clock;

    public BookingService(AppointmentRepository appointments, DoctorRepository doctors, BookingRule rules,
                          Validator<AppointmentRequest> validator, ViewAssembler views,
                          UnitOfWork work, ActivityLog log, Clock clock) {
        this.appointments = appointments;
        this.doctors = doctors;
        this.rules = rules;
        this.validator = validator;
        this.views = views;
        this.work = work;
        this.log = log;
        this.clock = clock;
    }

    public Result<Appointment> book(AppointmentRequest request) {
        ValidationResult check = validator.validate(request);
        if (!check.isValid()) {
            return check.toFailure();
        }
        return work.run(() -> create(request), EventType.APPOINTMENTS);
    }

    /** Books the first suitable doctor of the department who is free at that time (least busy that day first). */
    public Result<Appointment> bookByDepartment(String patientId, String departmentId, LocalDate date,
                                                LocalTime time, String reason) {
        List<Doctor> candidates = doctors.find(d -> d.departmentId().equals(departmentId) && d.active());
        candidates.sort(Comparator.comparingInt((Doctor d) -> appointments.findOccupying(d.id(), date).size())
                .thenComparing(Doctor::fullName));
        for (Doctor doctor : candidates) {
            AppointmentRequest request = new AppointmentRequest(patientId, doctor.id(), date, time, reason);
            if (validator.validate(request).isValid()
                    && rules.check(new BookingContext(patientId, doctor.id(), date, time, "")).isEmpty()) {
                return book(request);
            }
        }
        return Result.fail(Messages.get("booking-service.no-doctor-in-this-department", date, time));
    }

    private Result<Appointment> create(AppointmentRequest request) {
        Optional<String> problem = rules.check(new BookingContext(
                request.patientId(), request.doctorId(), request.date(), request.time(), ""));
        if (problem.isPresent()) {
            return Result.fail(problem.get());
        }
        Doctor doctor = doctors.findById(request.doctorId()).orElseThrow();
        Appointment appointment = new Appointment(appointments.nextId(), request.patientId(), request.doctorId(),
                request.date(), request.time(), doctor.schedule().slotMinutes(), AppointmentStatus.BOOKED,
                DisplayNames.clean(request.reason()), LocalDateTime.now(clock));
        appointments.save(appointment);
        log.record(ActivityKind.APPOINTMENT, "Appointment booked: " + views.patientName(request.patientId())
                + " with " + DisplayNames.doctor(doctor.fullName()) + " on " + request.date() + " at " + request.time());
        return Result.ok(appointment);
    }
}
