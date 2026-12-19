package com.careflow.validation.rules;

import com.careflow.util.Messages;
import com.careflow.validation.Rule;

import java.util.Optional;

public final class IntBetween implements Rule<Integer> {

    private final int min;
    private final int max;

    public IntBetween(int min, int max) {
        this.min = min;
        this.max = max;
    }

    @Override
    public Optional<String> violation(String label, Integer value) {
        if (value == null || (value >= min && value <= max)) {
            return Optional.empty();
        }
        return Optional.of(Messages.get("amount-between.must-be-between-and", label, min, max));
    }
}
