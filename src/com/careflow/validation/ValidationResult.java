package com.careflow.validation;

import com.careflow.util.Result;

import java.util.ArrayList;
import java.util.List;

/** Collects every problem found in one piece of input, so the user sees them all at once. */
public final class ValidationResult {

    private final List<String> errors = new ArrayList<>();

    public void add(String message) {
        errors.add(message);
    }

    public boolean isValid() {
        return errors.isEmpty();
    }

    public List<String> errors() {
        return List.copyOf(errors);
    }

    /** Converts the problems into a failed {@link Result} of any type. */
    public <T> Result<T> toFailure() {
        return Result.fail(errors);
    }
}
