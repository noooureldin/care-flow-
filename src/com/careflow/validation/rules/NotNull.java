package com.careflow.validation.rules;

import com.careflow.util.Messages;
import com.careflow.validation.Rule;

import java.util.Optional;

/** The value must be present (for dates, choices and other non-text values). */
public final class NotNull implements Rule<Object> {

    @Override
    public Optional<String> violation(String label, Object value) {
        return value == null ? Optional.of(Messages.get("not-blank.is-required", label)) : Optional.empty();
    }
}
