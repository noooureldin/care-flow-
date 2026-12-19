package com.careflow.service;

import com.careflow.util.Messages;
import com.careflow.dto.UserForm;
import com.careflow.event.EventType;
import com.careflow.model.ActivityKind;
import com.careflow.model.Doctor;
import com.careflow.model.Role;
import com.careflow.model.User;
import com.careflow.repository.DoctorRepository;
import com.careflow.repository.UserRepository;
import com.careflow.util.Result;
import com.careflow.validation.ValidationResult;
import com.careflow.validation.Validator;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/** Staff accounts: create, edit, activate and deactivate. */
public final class UserService {

    private final UserRepository users;
    private final DoctorRepository doctors;
    private final UserAccountFactory factory;
    private final Validator<UserForm> createValidator;
    private final Validator<UserForm> editValidator;
    private final UnitOfWork work;
    private final ActivityLog log;

    public UserService(UserRepository users, DoctorRepository doctors, UserAccountFactory factory,
                       Validator<UserForm> createValidator, Validator<UserForm> editValidator,
                       UnitOfWork work, ActivityLog log) {
        this.users = users;
        this.doctors = doctors;
        this.factory = factory;
        this.createValidator = createValidator;
        this.editValidator = editValidator;
        this.work = work;
        this.log = log;
    }

    public List<User> list() {
        List<User> all = users.findAll();
        all.sort(Comparator.comparing(User::role).thenComparing(User::fullName));
        return all;
    }

    public Result<User> create(UserForm form) {
        ValidationResult check = createValidator.validate(form);
        if (!check.isValid()) {
            return check.toFailure();
        }
        return work.run(() -> {
            Optional<String> problem = checkBusinessRules(form, null);
            if (problem.isPresent()) {
                return Result.fail(problem.get());
            }
            User user = factory.create(users.nextId(), form);
            users.save(user);
            log.record(ActivityKind.ADMIN, "Account created: " + user.username() + " (" + user.role().label() + ")");
            return Result.ok(user);
        }, EventType.USERS);
    }

    public Result<User> update(String userId, UserForm form, String actingUserId) {
        ValidationResult check = editValidator.validate(form);
        if (!check.isValid()) {
            return check.toFailure();
        }
        return work.run(() -> users.require(userId, "account").flatMap(existing -> {
            Optional<String> problem = checkBusinessRules(form, userId);
            if (problem.isPresent()) {
                return Result.fail(problem.get());
            }
            if (existing.role() == Role.ADMIN && form.role() != Role.ADMIN && activeAdmins() <= 1) {
                return Result.fail(Messages.get("user-service.the-last-active-administrator-cannot"));
            }
            if (userId.equals(actingUserId) && form.role() != existing.role()) {
                return Result.fail(Messages.get("user-service.you-cannot-change-your-own"));
            }
            User updated = factory.revise(existing, form);
            users.save(updated);
            log.record(ActivityKind.ADMIN, "Account updated: " + updated.username());
            return Result.ok(updated);
        }), EventType.USERS);
    }

    public Result<User> setActive(String userId, boolean active, String actingUserId) {
        return work.run(() -> users.require(userId, "account").flatMap(existing -> {
            if (!active && userId.equals(actingUserId)) {
                return Result.fail(Messages.get("user-service.you-cannot-deactivate-your-own"));
            }
            if (!active && existing.role() == Role.ADMIN && activeAdmins() <= 1) {
                return Result.fail(Messages.get("user-service.the-last-active-administrator-cannot-2"));
            }
            User updated = existing.withActive(active);
            users.save(updated);
            log.record(ActivityKind.ADMIN, (active ? "Account activated: " : "Account deactivated: ") + updated.username());
            return Result.ok(updated);
        }), EventType.USERS);
    }

    private Optional<String> checkBusinessRules(UserForm form, String ownId) {
        Optional<User> sameName = users.findByUsername(form.username());
        if (sameName.isPresent() && !sameName.get().id().equals(ownId)) {
            return Optional.of(Messages.get("user-service.the-username-is-already-taken", form.username().trim()));
        }
        if (form.role() == Role.DOCTOR) {
            if (form.doctorId() == null || form.doctorId().isBlank()) {
                return Optional.of(Messages.get("user-service.a-doctor-account-must-be"));
            }
            Optional<Doctor> doctor = doctors.findById(form.doctorId());
            if (doctor.isEmpty()) {
                return Optional.of(Messages.get("user-service.the-selected-doctor-profile-does"));
            }
            boolean linked = users.find(u -> u.doctorId().equals(form.doctorId()) && !u.id().equals(ownId)).size() > 0;
            if (linked) {
                return Optional.of(Messages.get("user-service.that-doctor-profile-already-has"));
            }
        }
        return Optional.empty();
    }

    private long activeAdmins() {
        return users.find(u -> u.role() == Role.ADMIN && u.active()).size();
    }
}
