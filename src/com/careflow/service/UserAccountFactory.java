package com.careflow.service;

import com.careflow.dto.UserForm;
import com.careflow.model.Role;
import com.careflow.model.User;
import com.careflow.util.DisplayNames;

/**
 * Factory: the one place that knows how an account of each role is put together
 * (hashing the password, linking doctors to their profile, leaving the link
 * empty for everyone else). Callers just ask for "an account for this form".
 */
public final class UserAccountFactory {

    private final PasswordHasher hasher;

    public UserAccountFactory(PasswordHasher hasher) {
        this.hasher = hasher;
    }

    public User create(String id, UserForm form) {
        String salt = hasher.newSalt();
        return new User(id, form.username().trim(), DisplayNames.clean(form.fullName()), form.role(),
                linkFor(form), hasher.hash(form.password(), salt), salt, true);
    }

    /** New details for an existing account; the password only changes when a new one is given. */
    public User revise(User existing, UserForm form) {
        User updated = new User(existing.id(), form.username().trim(), DisplayNames.clean(form.fullName()), form.role(),
                linkFor(form), existing.passwordHash(), existing.salt(), existing.active());
        if (form.password() != null && !form.password().isEmpty()) {
            String salt = hasher.newSalt();
            updated = updated.withPassword(hasher.hash(form.password(), salt), salt);
        }
        return updated;
    }

    private String linkFor(UserForm form) {
        return form.role() == Role.DOCTOR && form.doctorId() != null ? form.doctorId() : "";
    }
}
