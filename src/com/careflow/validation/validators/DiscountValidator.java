package com.careflow.validation.validators;

import com.careflow.util.Messages;
import com.careflow.dto.DiscountForm;
import com.careflow.model.Discount;
import com.careflow.model.DiscountType;
import com.careflow.validation.FieldCheck;
import com.careflow.validation.ValidationResult;
import com.careflow.validation.Validator;
import com.careflow.validation.rules.MaxLength;
import com.careflow.validation.rules.NotNull;
import com.careflow.validation.rules.PositiveAmount;

import java.math.BigDecimal;

/** Shape of a discount. Whether it exceeds the invoice total is decided by the billing service. */
public final class DiscountValidator implements Validator<DiscountForm> {

    private final FieldCheck<DiscountType> type = FieldCheck.of("Discount type", new NotNull());
    private final FieldCheck<BigDecimal> value = FieldCheck.of("Discount value", new NotNull(), new PositiveAmount());
    private final FieldCheck<String> reason = FieldCheck.of("Reason", new MaxLength(100));

    @Override
    public ValidationResult validate(DiscountForm form) {
        ValidationResult result = new ValidationResult();
        type.validate(form.type(), result);
        value.validate(form.value(), result);
        reason.validate(form.reason(), result);
        if (result.isValid() && form.type() == DiscountType.PERCENTAGE && form.value().compareTo(Discount.MAX_PERCENT) > 0) {
            result.add(Messages.get("discount-validator.a-percentage-discount-cannot-exceed"));
        }
        return result;
    }
}
