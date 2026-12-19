package com.careflow.validation.rules;

import com.careflow.util.Messages;
import com.careflow.validation.Rule;

import java.util.Optional;

/** Optional whole number typed into a text field, within inclusive limits. Blank is accepted. */
public final class IntegerText implements Rule<String> {

    private final int min;
    private final int max;

    public IntegerText(int min, int max) {
        this.min = min;
        this.max = max;
    }

    @Override
    public Optional<String> violation(String label, String value) {
        if (value == null || value.isBlank()) {
            return Optional.empty();
        }
        try {
            int number = Integer.parseInt(value.trim());
            if (number < min || number > max) {
                return Optional.of(Messages.get("amount-between.must-be-between-and", label, min, max));
            }
            return Optional.empty();
        } catch (NumberFormatException e) {
            return Optional.of(Messages.get("integer-text.must-be-a-whole-number", label));
        }
    }
}
