package com.careflow.validation;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

/**
 * A named field together with the rules it must satisfy. Rules run in order
 * and only the first violation is reported, so one bad field produces one
 * clear message instead of a pile of overlapping ones.
 */
public final class FieldCheck<T> {

    private final String label;
    private final List<Rule<? super T>> rules;

    private FieldCheck(String label, List<Rule<? super T>> rules) {
        this.label = label;
        this.rules = rules;
    }

    @SafeVarargs
    public static <T> FieldCheck<T> of(String label, Rule<? super T>... rules) {
        List<Rule<? super T>> copy = new ArrayList<>(Arrays.asList(rules));
        return new FieldCheck<T>(label, List.copyOf(copy));
    }

    /** Returns the value, or throws if a rule rejects it; for models that must never hold an invalid value. */
    public T require(T value) {
        ValidationResult result = new ValidationResult();
        validate(value, result);
        if (!result.isValid()) {
            throw new IllegalArgumentException(result.errors().get(0));
        }
        return value;
    }

    public void validate(T value, ValidationResult result) {
        for (Rule<? super T> rule : rules) {
            Optional<String> problem = rule.violation(label, value);
            if (problem.isPresent()) {
                result.add(problem.get());
                return;
            }
        }
    }
}
