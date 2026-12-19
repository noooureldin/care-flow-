package com.careflow.validation.rules;

import com.careflow.util.Messages;
import com.careflow.validation.Rule;

import java.util.Optional;

public final class MinLength implements Rule<String> {

    private final int min;

    public MinLength(int min) {
        this.min = min;
    }

    @Override
    public Optional<String> violation(String label, String value) {
        if (value == null || value.isBlank() || value.trim().length() >= min) {
            return Optional.empty();
        }
        return Optional.of(Messages.get("min-length.must-be-at-least-characters", label, min));
    }
}
