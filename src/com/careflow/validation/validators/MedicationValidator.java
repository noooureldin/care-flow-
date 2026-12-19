package com.careflow.validation.validators;

import com.careflow.model.Medication;
import com.careflow.dto.MedicationForm;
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

public final class MedicationValidator implements Validator<MedicationForm> {

    private final FieldCheck<String> category = FieldCheck.of("Category", new NotBlank(), new MaxLength(40));
    private final FieldCheck<Integer> stock = FieldCheck.of("Stock", new NotNull(), new IntBetween(0, 100_000));
    private final FieldCheck<Integer> reorder = FieldCheck.of("Reorder level", new NotNull(), new IntBetween(0, 100_000));
    private final FieldCheck<BigDecimal> price =
            FieldCheck.of("Unit price", new NotNull(), new PositiveAmount(), new AmountBetween(0, 100_000));

    @Override
    public ValidationResult validate(MedicationForm form) {
        ValidationResult result = new ValidationResult();
        Medication.NAME.validate(form.name(), result);
        category.validate(form.category(), result);
        stock.validate(form.stock(), result);
        reorder.validate(form.reorderLevel(), result);
        price.validate(form.unitPrice(), result);
        return result;
    }
}
