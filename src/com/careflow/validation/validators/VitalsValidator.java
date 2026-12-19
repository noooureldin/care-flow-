package com.careflow.validation.validators;

import com.careflow.dto.VitalsInput;
import com.careflow.validation.FieldCheck;
import com.careflow.validation.ValidationResult;
import com.careflow.validation.Validator;
import com.careflow.validation.rules.BloodPressure;
import com.careflow.validation.rules.DecimalText;
import com.careflow.validation.rules.IntegerText;

/** Vital signs are optional, but every value that is entered must be plausible. */
public final class VitalsValidator implements Validator<VitalsInput> {

    private final FieldCheck<String> bloodPressure = FieldCheck.of("Blood pressure", new BloodPressure());
    private final FieldCheck<String> heartRate = FieldCheck.of("Heart rate", new IntegerText(20, 250));
    private final FieldCheck<String> temperature = FieldCheck.of("Temperature", new DecimalText(30, 45));
    private final FieldCheck<String> oxygen = FieldCheck.of("Oxygen saturation", new IntegerText(50, 100));

    @Override
    public ValidationResult validate(VitalsInput input) {
        ValidationResult result = new ValidationResult();
        bloodPressure.validate(input.bloodPressure(), result);
        heartRate.validate(input.heartRate(), result);
        temperature.validate(input.temperature(), result);
        oxygen.validate(input.oxygen(), result);
        return result;
    }
}
