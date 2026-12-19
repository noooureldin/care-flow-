package com.careflow.validation.rules;

import com.careflow.util.Messages;
import com.careflow.validation.Rule;

import java.util.Optional;

/** Optional decimal number typed into a text field, within inclusive limits. Blank is accepted. */
public final class DecimalText implements Rule<String> {

    private final double min;
    private final double max;

    public DecimalText(double min, double max) {
        this.min = min;
        this.max = max;
    }

    @Override
    public Optional<String> violation(String label, String value) {
        if (value == null || value.isBlank()) {
            return Optional.empty();
        }
        try {
            double number = Double.parseDouble(value.trim());
            if (Double.isNaN(number) || number < min || number > max) {
                return Optional.of(Messages.get("amount-between.must-be-between-and", label, min, max));
            }
            return Optional.empty();
        } catch (NumberFormatException e) {
            return Optional.of(Messages.get("decimal-text.must-be-a-number", label));
        }
    }
}
