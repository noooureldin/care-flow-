package com.careflow.repository;

import com.careflow.model.Role;
import com.careflow.model.User;

import java.util.Optional;

public final class UserRepository extends CsvRepository<User> {

    public UserRepository() {
        super("users", "U-", 1, 3);
    }

    @Override
    protected String[] header() {
        return new String[]{"id", "username", "fullName", "role", "doctorId", "passwordHash", "salt", "active"};
    }

    @Override
    protected String[] toRow(User u) {
        return Row.of(u.id(), u.username(), u.fullName(), u.role(), u.doctorId(), u.passwordHash(), u.salt(), u.active());
    }

    @Override
    protected User fromRow(Row r) {
        return new User(r.text(0), r.text(1), r.text(2), r.choice(Role.class, 3), r.text(4), r.text(5), r.text(6), r.flag(7));
    }

    public Optional<User> findByUsername(String username) {
        return find(u -> u.username().equalsIgnoreCase(username.trim())).stream().findFirst();
    }
}
