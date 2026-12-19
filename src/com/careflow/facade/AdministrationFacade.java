package com.careflow.facade;

import com.careflow.dto.UserForm;
import com.careflow.model.User;
import com.careflow.security.Session;
import com.careflow.service.SettingsService;
import com.careflow.service.UserService;
import com.careflow.util.Result;
import java.util.List;
import java.util.Map;

/** The administration operations: hands each request to the service that owns it. */
final class AdministrationFacade implements AdministrationOperations {

    private final SettingsService settings;
    private final UserService users;
    private final Session session;

    AdministrationFacade(SettingsService settings, UserService users, Session session) {
        this.settings = settings;
        this.users = users;
        this.session = session;
    }

    @Override
    public Result<List<User>> users() {
        return Result.ok(users.list());
    }

    @Override
    public Result<User> createUser(UserForm form) {
        return users.create(form);
    }

    @Override
    public Result<User> updateUser(String userId, UserForm form) {
        return users.update(userId, form, session.user().map(User::id).orElse(""));
    }

    @Override
    public Result<User> setUserActive(String userId, boolean active) {
        return users.setActive(userId, active, session.user().map(User::id).orElse(""));
    }

    @Override
    public Result<Map<String, String>> settings() {
        return Result.ok(settings.all());
    }

    @Override
    public Result<Map<String, String>> updateSettings(Map<String, String> changes) {
        return settings.update(changes);
    }
}
