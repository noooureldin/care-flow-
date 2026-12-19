package com.careflow.facade;

import com.careflow.dto.LoginForm;
import com.careflow.model.User;
import com.careflow.security.Permission;
import com.careflow.security.RolePolicy;
import com.careflow.security.Session;
import com.careflow.service.AuthService;
import com.careflow.service.SettingsService;
import com.careflow.util.Result;
import java.util.Optional;

/** The session operations: hands each request to the service that owns it. */
final class SessionFacade implements SessionOperations {

    private final AuthService auth;
    private final SettingsService settings;
    private final Session session;
    private final RolePolicy policy;

    SessionFacade(AuthService auth, SettingsService settings, Session session, RolePolicy policy) {
        this.auth = auth;
        this.settings = settings;
        this.session = session;
        this.policy = policy;
    }

    @Override
    public Result<User> login(String username, String password) {
        Result<User> result = auth.login(new LoginForm(username, password));
        result.ifOk(session::signIn);
        return result;
    }

    @Override
    public void logout() {
        session.signOut();
    }

    @Override
    public Optional<User> currentUser() {
        return session.user();
    }

    @Override
    public boolean can(Permission permission) {
        return session.user().map(u -> policy.allows(u.role(), permission)).orElse(false);
    }

    @Override
    public String hospitalName() {
        return settings.text(SettingsService.HOSPITAL_NAME);
    }

    @Override
    public String currency() {
        return settings.text(SettingsService.CURRENCY);
    }
}
