package com.careflow.validation.validators;

import com.careflow.dto.PrescriptionLine;
import com.careflow.validation.FieldCheck;
import com.careflow.validation.ValidationResult;
import com.careflow.validation.Validator;
import com.careflow.validation.rules.IntBetween;
import com.careflow.validation.rules.MaxLength;
import com.careflow.validation.rules.NotBlank;
import com.careflow.validation.rules.NotNull;

public final class PrescriptionLineValidator implements Validator<PrescriptionLine> {

    private final FieldCheck<String> medication = FieldCheck.of("Medication", new NotBlank());
    private final FieldCheck<String> dosage = FieldCheck.of("Dosage", new NotBlank(), new MaxLength(60));
    private final FieldCheck<Integer> timesPerDay = FieldCheck.of("Frequency (times per day)", new NotNull(), new IntBetween(1, 6));
    private final FieldCheck<Integer> duration = FieldCheck.of("Duration (days)", new NotNull(), new IntBetween(1, 365));
    private final FieldCheck<String> instructions = FieldCheck.of("Instructions", new MaxLength(200));
    private final FieldCheck<Integer> quantity = FieldCheck.of("Quantity", new NotNull(), new IntBetween(1, 1000));

    @Override
    public ValidationResult validate(PrescriptionLine line) {
        ValidationResult result = new ValidationResult();
        medication.validate(line.medicationId(), result);
        dosage.validate(line.dosage(), result);
        timesPerDay.validate(line.timesPerDay(), result);
        duration.validate(line.durationDays(), result);
        instructions.validate(line.instructions(), result);
        quantity.validate(line.quantity(), result);
        return result;
    }
}
