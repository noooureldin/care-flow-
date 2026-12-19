package com.careflow.service;

import com.careflow.util.Messages;
import com.careflow.dto.DoctorForm;
import com.careflow.event.EventType;
import com.careflow.model.ActivityKind;
import com.careflow.model.Appointment;
import com.careflow.model.AppointmentStatus;
import com.careflow.model.Department;
import com.careflow.model.Doctor;
import com.careflow.model.WorkingSchedule;
import com.careflow.repository.AppointmentRepository;
import com.careflow.repository.DepartmentRepository;
import com.careflow.repository.DoctorRepository;
import com.careflow.util.DisplayNames;
import com.careflow.util.Money;
import com.careflow.util.Result;
import com.careflow.validation.ValidationResult;
import com.careflow.validation.Validator;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/** Adds, edits and deactivates doctors together with their working schedule and fee. */
public final class DoctorService {

    private final DoctorRepository doctors;
    private final DepartmentRepository departments;
    private final AppointmentRepository appointments;
    private final Validator<DoctorForm> validator;
    private final UnitOfWork work;
    private final ActivityLog log;
    private final Clock clock;

    public DoctorService(DoctorRepository doctors, DepartmentRepository departments, AppointmentRepository appointments,
                         Validator<DoctorForm> validator, UnitOfWork work, ActivityLog log, Clock clock) {
        this.doctors = doctors;
        this.departments = departments;
        this.appointments = appointments;
        this.validator = validator;
        this.work = work;
        this.log = log;
        this.clock = clock;
    }

    public Result<Doctor> add(DoctorForm form) {
        ValidationResult check = validator.validate(form);
        if (!check.isValid()) {
            return check.toFailure();
        }
        return work.run(() -> {
            Optional<String> departmentProblem = checkDepartment(form.departmentId());
            if (departmentProblem.isPresent()) {
                return Result.fail(departmentProblem.get());
            }
            Doctor doctor = new Doctor(doctors.nextId(), DisplayNames.stripDoctorTitle(form.fullName()),
                    DisplayNames.clean(form.specialty()), form.departmentId(), scheduleOf(form),
                    Money.scale(form.fee()), true);
            doctors.save(doctor);
            log.record(ActivityKind.ADMIN, "Doctor added: " + DisplayNames.doctor(doctor.fullName()));
            return Result.ok(doctor);
        }, EventType.STAFF);
    }

    public Result<Doctor> update(String doctorId, DoctorForm form) {
        ValidationResult check = validator.validate(form);
        if (!check.isValid()) {
            return check.toFailure();
        }
        return work.run(() -> doctors.require(doctorId, "doctor").flatMap(existing -> {
            Optional<String> departmentProblem = checkDepartment(form.departmentId());
            if (departmentProblem.isPresent()) {
                return Result.fail(departmentProblem.get());
            }
            WorkingSchedule schedule = scheduleOf(form);
            long stranded = upcoming(doctorId).stream()
                    .filter(a -> !schedule.worksOn(a.date()) || !schedule.covers(a.startTime(), a.durationMinutes()))
                    .count();
            if (stranded > 0) {
                return Result.fail(Messages.get("doctor-service.upcoming-appointment-s-would-fall", stranded));
            }
            Doctor updated = new Doctor(doctorId, DisplayNames.stripDoctorTitle(form.fullName()),
                    DisplayNames.clean(form.specialty()), form.departmentId(), schedule,
                    Money.scale(form.fee()), existing.active());
            doctors.save(updated);
            log.record(ActivityKind.ADMIN, "Doctor updated: " + DisplayNames.doctor(updated.fullName()));
            return Result.ok(updated);
        }), EventType.STAFF);
    }

    public Result<Doctor> setActive(String doctorId, boolean active) {
        return work.run(() -> doctors.require(doctorId, "doctor").flatMap(existing -> {
            if (!active && !upcoming(doctorId).isEmpty()) {
                return Result.fail(Messages.get("doctor-service.this-doctor-still-has-upcoming", upcoming(doctorId).size()));
            }
            if (active) {
                Optional<Department> department = departments.findById(existing.departmentId());
                if (department.isEmpty() || !department.get().active()) {
                    return Result.fail(Messages.get("doctor-service.the-doctor-s-department-is"));
                }
            }
            Doctor updated = existing.withActive(active);
            doctors.save(updated);
            log.record(ActivityKind.ADMIN, (active ? "Doctor activated: " : "Doctor deactivated: ")
                    + DisplayNames.doctor(updated.fullName()));
            return Result.ok(updated);
        }), EventType.STAFF);
    }

    private Optional<String> checkDepartment(String departmentId) {
        Optional<Department> department = departments.findById(departmentId);
        if (department.isEmpty()) {
            return Optional.of(Messages.get("doctor-service.the-selected-department-does-not"));
        }
        if (!department.get().active()) {
            return Optional.of(Messages.get("doctor-service.the-selected-department-is-inactive"));
        }
        return Optional.empty();
    }

    private List<Appointment> upcoming(String doctorId) {
        LocalDate today = LocalDate.now(clock);
        return appointments.find(a -> a.doctorId().equals(doctorId) && !a.date().isBefore(today)
                && (a.status() == AppointmentStatus.BOOKED || a.status() == AppointmentStatus.CHECKED_IN
                || a.status() == AppointmentStatus.IN_PROGRESS));
    }

    private WorkingSchedule scheduleOf(DoctorForm form) {
        return new WorkingSchedule(form.workingDays(), form.workStart(), form.workEnd(), form.slotMinutes());
    }
}
