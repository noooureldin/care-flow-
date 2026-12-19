package com.careflow.facade;

import com.careflow.model.User;
import com.careflow.security.Permission;
import com.careflow.util.Result;
import java.util.Optional;

/** Who is signed in and the hospital-wide facts every screen shows. Open to everyone. */
public interface SessionOperations {

    Result<User> login(String username, String password);

    void logout();

    Optional<User> currentUser();

    boolean can(Permission permission);

    String hospitalName();

    String currency();
}
