package com.careflow.validation.validators;

import com.careflow.validation.FieldCheck;
import com.careflow.validation.ValidationResult;
import com.careflow.validation.Validator;
import com.careflow.validation.rules.MaxLength;
import com.careflow.validation.rules.NotBlank;

/** A single free-text value (a rejection reason, a note) with a label and a length limit. */
public final class TextValidator implements Validator<String> {

    private final FieldCheck<String> field;

    public TextValidator(String label, boolean required, int maxLength) {
        this.field = required
                ? FieldCheck.of(label, new NotBlank(), new MaxLength(maxLength))
                : FieldCheck.of(label, new MaxLength(maxLength));
    }

    @Override
    public ValidationResult validate(String input) {
        ValidationResult result = new ValidationResult();
        field.validate(input, result);
        return result;
    }
}
