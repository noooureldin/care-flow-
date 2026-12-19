package com.careflow.validation.rules;

import com.careflow.util.Messages;
import com.careflow.validation.Rule;

import java.util.Optional;
import java.util.regex.Pattern;

/** 3 to 20 lowercase letters, digits, dots or underscores. */
public final class Username implements Rule<String> {

    private static final Pattern ALLOWED = Pattern.compile("^[a-z0-9._]{3,20}$");

    @Override
    public Optional<String> violation(String label, String value) {
        if (value == null || value.isBlank() || ALLOWED.matcher(value.trim()).matches()) {
            return Optional.empty();
        }
        return Optional.of(Messages.get("username.must-be-characters-lowercase-letters", label));
    }
}
