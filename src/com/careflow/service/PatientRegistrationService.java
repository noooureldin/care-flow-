package com.careflow.service;

import com.careflow.util.Messages;
import com.careflow.dto.PatientForm;
import com.careflow.event.EventType;
import com.careflow.model.ActivityKind;
import com.careflow.model.AppointmentStatus;
import com.careflow.model.Patient;
import com.careflow.repository.AppointmentRepository;
import com.careflow.repository.PatientRepository;
import com.careflow.util.DisplayNames;
import com.careflow.util.Result;
import com.careflow.validation.ValidationResult;
import com.careflow.validation.Validator;

import java.time.Clock;
import java.time.LocalDate;
import java.util.Optional;

/** Creates, edits and (de)activates patient records. Searching and history live in their own classes. */
public final class PatientRegistrationService {

    private final PatientRepository patients;
    private final AppointmentRepository appointments;
    private final Validator<PatientForm> validator;
    private final UnitOfWork work;
    private final ActivityLog log;
    private final Clock clock;

    public PatientRegistrationService(PatientRepository patients, AppointmentRepository appointments,
                                      Validator<PatientForm> validator, UnitOfWork work, ActivityLog log, Clock clock) {
        this.patients = patients;
        this.appointments = appointments;
        this.validator = validator;
        this.work = work;
        this.log = log;
        this.clock = clock;
    }

    public Result<Patient> register(PatientForm form) {
        ValidationResult check = validator.validate(form);
        if (!check.isValid()) {
            return check.toFailure();
        }
        return work.run(() -> {
            Optional<Patient> duplicate = patients.findSamePerson(form.fullName(), form.dateOfBirth(), null);
            if (duplicate.isPresent()) {
                return Result.fail(Messages.get("patient-registration-service.this-patient-is-already-registered", duplicate.get().id()));
            }
            Patient patient = new Patient(patients.nextId(), DisplayNames.clean(form.fullName()), form.phone().trim(),
                    DisplayNames.clean(form.address()), form.dateOfBirth(),
                    DisplayNames.clean(form.emergencyContactName()), form.emergencyContactPhone().trim(),
                    DisplayNames.clean(form.allergies()), true, LocalDate.now(clock));
            patients.save(patient);
            log.record(ActivityKind.PATIENT, "New patient registered: " + patient.fullName());
            return Result.ok(patient);
        }, EventType.PATIENTS);
    }

    public Result<Patient> update(String patientId, PatientForm form) {
        ValidationResult check = validator.validate(form);
        if (!check.isValid()) {
            return check.toFailure();
        }
        return work.run(() -> patients.require(patientId, "patient").flatMap(existing -> {
            Optional<Patient> duplicate = patients.findSamePerson(form.fullName(), form.dateOfBirth(), patientId);
            if (duplicate.isPresent()) {
                return Result.fail(Messages.get("patient-registration-service.another-patient-already-has-this", duplicate.get().id()));
            }
            Patient old = existing;
            Patient updated = new Patient(old.id(), DisplayNames.clean(form.fullName()), form.phone().trim(),
                    DisplayNames.clean(form.address()), form.dateOfBirth(),
                    DisplayNames.clean(form.emergencyContactName()), form.emergencyContactPhone().trim(),
                    DisplayNames.clean(form.allergies()), old.active(), old.registeredOn());
            patients.save(updated);
            log.record(ActivityKind.PATIENT, "Patient details updated: " + updated.fullName());
            return Result.ok(updated);
        }), EventType.PATIENTS);
    }

    public Result<Patient> setActive(String patientId, boolean active) {
        return work.run(() -> patients.require(patientId, "patient").flatMap(existing -> {
            if (!active) {
                LocalDate today = LocalDate.now(clock);
                boolean hasUpcoming = appointments.find(a -> a.patientId().equals(patientId)
                        && !a.date().isBefore(today)
                        && (a.status() == AppointmentStatus.BOOKED || a.status() == AppointmentStatus.CHECKED_IN
                        || a.status() == AppointmentStatus.IN_PROGRESS)).size() > 0;
                if (hasUpcoming) {
                    return Result.fail(Messages.get("patient-registration-service.this-patient-has-upcoming-appointments"));
                }
            }
            Patient updated = existing.withActive(active);
            patients.save(updated);
            log.record(ActivityKind.PATIENT, (active ? "Patient reactivated: " : "Patient deactivated: ") + updated.fullName());
            return Result.ok(updated);
        }), EventType.PATIENTS);
    }
}
