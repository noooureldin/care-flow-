package com.careflow.validation.validators;

import com.careflow.dto.TestForm;
import com.careflow.validation.FieldCheck;
import com.careflow.validation.ValidationResult;
import com.careflow.validation.Validator;
import com.careflow.validation.rules.AmountBetween;
import com.careflow.validation.rules.MaxLength;
import com.careflow.validation.rules.NotBlank;
import com.careflow.validation.rules.NotNull;

import java.math.BigDecimal;

public final class TestRequestValidator implements Validator<TestForm> {

    private final FieldCheck<String> name = FieldCheck.of("Test name", new NotBlank(), new MaxLength(80));
    private final FieldCheck<BigDecimal> price = FieldCheck.of("Test price", new NotNull(), new AmountBetween(0, 100_000));

    @Override
    public ValidationResult validate(TestForm form) {
        ValidationResult result = new ValidationResult();
        name.validate(form.name(), result);
        price.validate(form.price(), result);
        return result;
    }
}
