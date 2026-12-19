package com.careflow.validation.rules;

import com.careflow.util.Messages;
import com.careflow.validation.Rule;

import java.util.Optional;

public final class MaxLength implements Rule<String> {

    private final int max;

    public MaxLength(int max) {
        this.max = max;
    }

    @Override
    public Optional<String> violation(String label, String value) {
        if (value == null || value.trim().length() <= max) {
            return Optional.empty();
        }
        return Optional.of(Messages.get("max-length.must-be-at-most-characters", label, max));
    }
}
