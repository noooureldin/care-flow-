package com.careflow.validation.rules;

import com.careflow.util.Messages;
import com.careflow.validation.Rule;

import java.time.Clock;
import java.time.LocalDate;
import java.time.Period;
import java.util.Optional;

/**
 * The age that results from a date of birth must lie between {@code min} and
 * {@code max} years. This is the single place where "a patient's age must be
 * positive and realistic" is defined; change the limits here and every form
 * that uses the rule follows.
 */
public final class AgeRange implements Rule<LocalDate> {

    private final int min;
    private final int max;
    private final Clock clock;

    public AgeRange(int min, int max, Clock clock) {
        this.min = min;
        this.max = max;
        this.clock = clock;
    }

    @Override
    public Optional<String> violation(String label, LocalDate value) {
        if (value == null) {
            return Optional.empty();
        }
        LocalDate today = LocalDate.now(clock);
        if (value.isAfter(today)) {
            return Optional.of(Messages.get("age-range.gives-a-negative-age-it", label));
        }
        int age = Period.between(value, today).getYears();
        if (age < min) {
            return Optional.of(Messages.get("age-range.gives-an-age-below-years", label, min));
        }
        if (age > max) {
            return Optional.of(Messages.get("age-range.gives-an-age-above-years", label, max));
        }
        return Optional.empty();
    }
}
