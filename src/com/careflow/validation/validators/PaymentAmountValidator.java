package com.careflow.validation.validators;

import com.careflow.validation.FieldCheck;
import com.careflow.validation.ValidationResult;
import com.careflow.validation.Validator;
import com.careflow.validation.rules.NotNull;
import com.careflow.validation.rules.PositiveAmount;

import java.math.BigDecimal;

/** A payment must be a positive amount with at most two decimals; the invoice balance is checked by the service. */
public final class PaymentAmountValidator implements Validator<BigDecimal> {

    private final FieldCheck<BigDecimal> amount = FieldCheck.of("Payment amount", new NotNull(), new PositiveAmount());

    @Override
    public ValidationResult validate(BigDecimal input) {
        ValidationResult result = new ValidationResult();
        amount.validate(input, result);
        return result;
    }
}
