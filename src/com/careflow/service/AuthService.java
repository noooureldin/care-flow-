package com.careflow.service;

import com.careflow.util.Messages;
import com.careflow.dto.LoginForm;
import com.careflow.model.User;
import com.careflow.repository.UserRepository;
import com.careflow.util.Result;
import com.careflow.validation.ValidationResult;
import com.careflow.validation.Validator;

import java.util.Optional;

/** Checks credentials. Whoever is signed in is tracked separately by the Session. */
public final class AuthService {


    private final UserRepository users;
    private final PasswordHasher hasher;
    private final Validator<LoginForm> validator;

    public AuthService(UserRepository users, PasswordHasher hasher, Validator<LoginForm> validator) {
        this.users = users;
        this.hasher = hasher;
        this.validator = validator;
    }

    public Result<User> login(LoginForm form) {
        ValidationResult check = validator.validate(form);
        if (!check.isValid()) {
            return check.toFailure();
        }
        Optional<User> user = users.findByUsername(form.username());
        // the same message for "no such user" and "wrong password", so usernames cannot be probed
        if (user.isEmpty() || !hasher.matches(form.password(), user.get().salt(), user.get().passwordHash())) {
            return Result.fail(Messages.get("auth-service.incorrect-username-or-password"));
        }
        if (!user.get().active()) {
            return Result.fail(Messages.get("auth-service.this-account-has-been-deactivated"));
        }
        return Result.ok(user.get());
    }
}
