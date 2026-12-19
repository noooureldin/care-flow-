package com.careflow.validation.rules;

import com.careflow.util.Messages;
import com.careflow.validation.Rule;

import java.util.Collection;
import java.util.Optional;

/** A collection (selected days, list of lines) must contain at least one element. */
public final class NotEmpty implements Rule<Collection<?>> {

    @Override
    public Optional<String> violation(String label, Collection<?> value) {
        return value == null || value.isEmpty() ? Optional.of(Messages.get("not-empty.select-at-least-one", label.toLowerCase())) : Optional.empty();
    }
}
