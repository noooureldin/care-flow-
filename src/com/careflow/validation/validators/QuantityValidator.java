package com.careflow.validation.validators;

import com.careflow.validation.FieldCheck;
import com.careflow.validation.ValidationResult;
import com.careflow.validation.Validator;
import com.careflow.validation.rules.IntBetween;
import com.careflow.validation.rules.NotNull;

/** A whole quantity (stock to add, items to dispense) between 1 and a limit. */
public final class QuantityValidator implements Validator<Integer> {

    private final FieldCheck<Integer> field;

    public QuantityValidator(String label, int max) {
        this.field = FieldCheck.of(label, new NotNull(), new IntBetween(1, max));
    }

    @Override
    public ValidationResult validate(Integer input) {
        ValidationResult result = new ValidationResult();
        field.validate(input, result);
        return result;
    }
}
