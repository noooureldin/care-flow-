package com.careflow.validation;

import java.util.Optional;

/**
 * One small, reusable check on a single value (for example "is not blank" or
 * "is not in the future"). Each rule lives in its own class, so changing or
 * adding a rule never touches any other.
 *
 * @param <T> type of value checked
 */
@FunctionalInterface
public interface Rule<T> {

    /**
     * @param label human-readable name of the field, used in the message
     * @return the problem description, or empty when the value is acceptable
     */
    Optional<String> violation(String label, T value);
}
