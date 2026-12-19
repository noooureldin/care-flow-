package com.careflow.validation.validators;

import com.careflow.dto.ConsultationForm;
import com.careflow.dto.VitalsInput;
import com.careflow.validation.FieldCheck;
import com.careflow.validation.ValidationResult;
import com.careflow.validation.Validator;
import com.careflow.validation.rules.MaxLength;

public final class ConsultationFormValidator implements Validator<ConsultationForm> {

    private final FieldCheck<String> symptoms = FieldCheck.of("Symptoms", new MaxLength(1000));
    private final FieldCheck<String> diagnosis = FieldCheck.of("Diagnosis", new MaxLength(500));
    private final FieldCheck<String> notes = FieldCheck.of("Clinical notes", new MaxLength(2000));
    private final Validator<VitalsInput> vitals;

    public ConsultationFormValidator(Validator<VitalsInput> vitals) {
        this.vitals = vitals;
    }

    @Override
    public ValidationResult validate(ConsultationForm form) {
        ValidationResult result = new ValidationResult();
        symptoms.validate(form.symptoms(), result);
        diagnosis.validate(form.diagnosis(), result);
        notes.validate(form.notes(), result);
        VitalsInput input = form.vitals() == null ? VitalsInput.EMPTY : form.vitals();
        vitals.validate(input).errors().forEach(result::add);
        return result;
    }
}
