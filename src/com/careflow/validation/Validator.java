package com.careflow.validation;

/**
 * Checks one kind of input and reports every problem. Validators check the
 * input on its own (format, range, required fields); rules that need data from
 * the system, such as "the doctor must be active", belong to the services.
 */
@FunctionalInterface
public interface Validator<T> {

    ValidationResult validate(T input);
}
