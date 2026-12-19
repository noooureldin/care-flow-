package com.careflow.model;

import com.careflow.validation.Rule;
import com.careflow.validation.rules.NotBlank;
import com.careflow.validation.rules.PositiveAmount;

import java.math.BigDecimal;

/**
 * The structural rules every model record enforces in its constructor, so an
 * invalid object can never exist, whether it was built by a service or read
 * back from a damaged file. Business limits (a price ceiling, a maximum age)
 * stay in the validators; these are only the rules that hold for any value.
 */
final class Invariant {

    private Invariant() {
    }

    static int atLeast(int value, int minimum, String name) {
        if (value < minimum) {
            throw new IllegalArgumentException(name + " must be at least " + minimum);
        }
        return value;
    }

    /** Applies a validation rule, so the model and the form validators share one definition of it. */
    private static <T> T satisfy(Rule<T> rule, String name, T value) {
        rule.violation(name, value).ifPresent(message -> {
            throw new IllegalArgumentException(message);
        });
        return value;
    }

    static String notBlank(String value, String name) {
        return satisfy(new NotBlank(), name, value);
    }

    static BigDecimal notNegative(BigDecimal value, String name) {
        if (value.signum() < 0) {
            throw new IllegalArgumentException(name + " cannot be negative");
        }
        return value;
    }

    static BigDecimal positive(BigDecimal value, String name) {
        return satisfy(new PositiveAmount(), name, value);
    }
}
