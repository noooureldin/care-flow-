package com.careflow.validation.rules;

import com.careflow.util.Messages;
import com.careflow.validation.Rule;

import java.math.BigDecimal;
import java.util.Optional;

/** Strictly greater than zero, at most two decimal places. */
public final class PositiveAmount implements Rule<BigDecimal> {

    @Override
    public Optional<String> violation(String label, BigDecimal value) {
        if (value == null) {
            return Optional.empty();
        }
        if (value.signum() <= 0) {
            return Optional.of(Messages.get("positive-amount.must-be-greater-than-zero", label));
        }
        if (value.stripTrailingZeros().scale() > 2) {
            return Optional.of(Messages.get("amount-between.can-have-at-most-two", label));
        }
        return Optional.empty();
    }
}
