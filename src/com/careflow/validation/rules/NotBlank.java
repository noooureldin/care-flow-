package com.careflow.validation.rules;

import com.careflow.util.Messages;
import com.careflow.validation.Rule;

import java.util.Optional;

/** Text must contain at least one visible character. */
public final class NotBlank implements Rule<String> {

    @Override
    public Optional<String> violation(String label, String value) {
        return value == null || value.isBlank() ? Optional.of(Messages.get("not-blank.is-required", label)) : Optional.empty();
    }
}
