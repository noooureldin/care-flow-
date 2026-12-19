package com.careflow.validation.rules;

import com.careflow.util.Messages;
import com.careflow.validation.Rule;

import java.math.BigDecimal;
import java.util.Optional;

/** Money amount within inclusive limits and with at most two decimal places. */
public final class AmountBetween implements Rule<BigDecimal> {

    private final BigDecimal min;
    private final BigDecimal max;

    public AmountBetween(long min, long max) {
        this.min = BigDecimal.valueOf(min);
        this.max = BigDecimal.valueOf(max);
    }

    @Override
    public Optional<String> violation(String label, BigDecimal value) {
        if (value == null) {
            return Optional.empty();
        }
        if (value.stripTrailingZeros().scale() > 2) {
            return Optional.of(Messages.get("amount-between.can-have-at-most-two", label));
        }
        if (value.compareTo(min) < 0 || value.compareTo(max) > 0) {
            return Optional.of(Messages.get("amount-between.must-be-between-and", label, min.toPlainString(), max.toPlainString()));
        }
        return Optional.empty();
    }
}
