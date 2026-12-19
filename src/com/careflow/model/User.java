package com.careflow.model;

import java.util.Objects;

/**
 * A staff account. {@code doctorId} links a DOCTOR account to its doctor
 * profile and is empty for every other role.
 */
public record User(
        String id,
        String username,
        String fullName,
        Role role,
        String doctorId,
        String passwordHash,
        String salt,
        boolean active) implements Identifiable {

    public User {
        Objects.requireNonNull(id, "id");
        Invariant.notBlank(username, "Username");
        Objects.requireNonNull(fullName, "fullName");
        Objects.requireNonNull(role, "role");
        doctorId = doctorId == null ? "" : doctorId;
    }

    public User withActive(boolean value) {
        return new User(id, username, fullName, role, doctorId, passwordHash, salt, value);
    }

    public User withPassword(String newHash, String newSalt) {
        return new User(id, username, fullName, role, doctorId, newHash, newSalt, active);
    }
}
