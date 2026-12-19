package com.careflow.facade;

import com.careflow.util.Messages;
import com.careflow.model.Role;
import com.careflow.model.User;
import com.careflow.security.Session;

import com.careflow.util.Result;

import java.util.Optional;
import java.util.function.Supplier;

/**
 * A doctor may only work with their own clinic: their own queue, their own
 * consultations. This is data-level ownership, which the role table alone
 * cannot express, so it has its own small class.
 */
public final class DoctorScopeGuard {

    private final Session session;

    public DoctorScopeGuard(Session session) {
        this.session = session;
    }

    /** @return a refusal message when the signed-in doctor is not the owner, otherwise empty */
    public Optional<String> refusalFor(String doctorId) {
        Optional<User> user = session.user();
        if (user.isEmpty() || user.get().role() != Role.DOCTOR) {
            return Optional.empty();
        }
        return user.get().doctorId().equals(doctorId)
                ? Optional.empty()
                : Optional.of(Messages.get("doctor-scope-guard.access-denied-you-can-only"));
    }

    /** Runs {@code action} only when the signed-in doctor owns {@code doctorId}. */
    public <T> Result<T> guard(String doctorId, Supplier<Result<T>> action) {
        Optional<String> refusal = refusalFor(doctorId);
        return refusal.isPresent() ? Result.fail(refusal.get()) : action.get();
    }

    /** Like {@link #guard} for a record looked up by id; a missing record has no owner and is reported as not found. */
    public <T> Result<T> guardOwner(Optional<String> ownerDoctorId, Supplier<Result<T>> action) {
        return ownerDoctorId.isEmpty() ? Result.fail(Messages.get("doctor-scope-guard.the-record-does-not-exist")) : guard(ownerDoctorId.get(), action);
    }
}
