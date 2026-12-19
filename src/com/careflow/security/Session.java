package com.careflow.security;

import com.careflow.model.User;

import java.util.Optional;

/** Who is signed in right now. One session object is shared by the facade and the access proxy. */
public final class Session {

    private User current;

    public void signIn(User user) {
        this.current = user;
    }

    public void signOut() {
        this.current = null;
    }

    public Optional<User> user() {
        return Optional.ofNullable(current);
    }
}
