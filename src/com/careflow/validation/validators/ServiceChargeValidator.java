package com.careflow.validation.validators;

import com.careflow.dto.ServiceChargeForm;
import com.careflow.validation.FieldCheck;
import com.careflow.validation.ValidationResult;
import com.careflow.validation.Validator;
import com.careflow.validation.rules.AmountBetween;
import com.careflow.validation.rules.IntBetween;
import com.careflow.validation.rules.MaxLength;
import com.careflow.validation.rules.NotBlank;
import com.careflow.validation.rules.NotNull;
import com.careflow.validation.rules.PositiveAmount;

import java.math.BigDecimal;

public final class ServiceChargeValidator implements Validator<ServiceChargeForm> {

    private final FieldCheck<String> description = FieldCheck.of("Description", new NotBlank(), new MaxLength(80));
    private final FieldCheck<Integer> quantity = FieldCheck.of("Quantity", new NotNull(), new IntBetween(1, 100));
    private final FieldCheck<BigDecimal> price =
            FieldCheck.of("Unit price", new NotNull(), new PositiveAmount(), new AmountBetween(0, 1_000_000));

    @Override
    public ValidationResult validate(ServiceChargeForm form) {
        ValidationResult result = new ValidationResult();
        description.validate(form.description(), result);
        quantity.validate(form.quantity(), result);
        price.validate(form.unitPrice(), result);
        return result;
    }
}
