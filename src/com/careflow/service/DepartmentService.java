package com.careflow.service;

import com.careflow.util.Messages;
import com.careflow.dto.DepartmentForm;
import com.careflow.event.EventType;
import com.careflow.model.ActivityKind;
import com.careflow.model.Department;
import com.careflow.repository.DepartmentRepository;
import com.careflow.repository.DoctorRepository;
import com.careflow.util.DisplayNames;
import com.careflow.util.Result;
import com.careflow.validation.ValidationResult;
import com.careflow.validation.Validator;


/**
 * Departments are ordinary records, not an enum: adding "Oncology" is a data
 * change that needs no new code anywhere else (open/closed principle).
 */
public final class DepartmentService {

    private final DepartmentRepository departments;
    private final DoctorRepository doctors;
    private final Validator<DepartmentForm> validator;
    private final UnitOfWork work;
    private final ActivityLog log;

    public DepartmentService(DepartmentRepository departments, DoctorRepository doctors,
                             Validator<DepartmentForm> validator, UnitOfWork work, ActivityLog log) {
        this.departments = departments;
        this.doctors = doctors;
        this.validator = validator;
        this.work = work;
        this.log = log;
    }

    public Result<Department> add(DepartmentForm form) {
        ValidationResult check = validator.validate(form);
        if (!check.isValid()) {
            return check.toFailure();
        }
        return work.run(() -> {
            if (departments.findByName(form.name(), null).isPresent()) {
                return Result.fail(Messages.get("department-service.a-department-named-already-exists", DisplayNames.clean(form.name())));
            }
            Department department = new Department(departments.nextId(), DisplayNames.clean(form.name()),
                    DisplayNames.clean(form.description()), true);
            departments.save(department);
            log.record(ActivityKind.ADMIN, "Department added: " + department.name());
            return Result.ok(department);
        }, EventType.STAFF);
    }

    public Result<Department> update(String departmentId, DepartmentForm form) {
        ValidationResult check = validator.validate(form);
        if (!check.isValid()) {
            return check.toFailure();
        }
        return work.run(() -> departments.require(departmentId, "department").flatMap(existing -> {
            if (departments.findByName(form.name(), departmentId).isPresent()) {
                return Result.fail(Messages.get("department-service.another-department-already-uses-the", DisplayNames.clean(form.name())));
            }
            Department updated = new Department(departmentId, DisplayNames.clean(form.name()),
                    DisplayNames.clean(form.description()), existing.active());
            departments.save(updated);
            log.record(ActivityKind.ADMIN, "Department updated: " + updated.name());
            return Result.ok(updated);
        }), EventType.STAFF);
    }

    public Result<Department> setActive(String departmentId, boolean active) {
        return work.run(() -> departments.require(departmentId, "department").flatMap(existing -> {
            if (!active && doctors.find(d -> d.departmentId().equals(departmentId) && d.active()).size() > 0) {
                return Result.fail(Messages.get("department-service.deactivate-or-move-the-department"));
            }
            Department updated = existing.withActive(active);
            departments.save(updated);
            log.record(ActivityKind.ADMIN, (active ? "Department activated: " : "Department deactivated: ") + updated.name());
            return Result.ok(updated);
        }), EventType.STAFF);
    }
}
