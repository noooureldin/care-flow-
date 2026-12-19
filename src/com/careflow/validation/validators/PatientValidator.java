package com.careflow.validation.validators;

import com.careflow.util.Messages;
import com.careflow.model.Patient;
import com.careflow.dto.PatientForm;
import com.careflow.validation.FieldCheck;
import com.careflow.validation.ValidationResult;
import com.careflow.validation.Validator;
import com.careflow.validation.rules.AgeRange;
import com.careflow.validation.rules.MaxLength;
import com.careflow.validation.rules.MinLength;
import com.careflow.validation.rules.NotBlank;
import com.careflow.validation.rules.NotInFuture;
import com.careflow.validation.rules.NotNull;
import com.careflow.validation.rules.PhoneNumber;

import java.time.Clock;
import java.time.LocalDate;

/**
 * Format and range checks for patient data. Whether the patient already
 * exists is a question about stored data and is answered by the service.
 */
public final class PatientValidator implements Validator<PatientForm> {

    private final FieldCheck<String> address =
            FieldCheck.of("Address", new NotBlank(), new MinLength(5), new MaxLength(200));
    private final FieldCheck<LocalDate> dateOfBirth;
    private final FieldCheck<String> allergies =
            FieldCheck.of("Allergies", new MaxLength(200));

    public PatientValidator(Clock clock) {
        this.dateOfBirth = FieldCheck.of("Date of birth",
                new NotNull(), new NotInFuture(clock), new AgeRange(0, Patient.MAX_AGE_YEARS, clock));
    }

    @Override
    public ValidationResult validate(PatientForm form) {
        ValidationResult result = new ValidationResult();
        Patient.FULL_NAME.validate(form.fullName(), result);
        Patient.PHONE.validate(form.phone(), result);
        address.validate(form.address(), result);
        dateOfBirth.validate(form.dateOfBirth(), result);
        Patient.CONTACT_NAME.validate(form.emergencyContactName(), result);
        Patient.CONTACT_PHONE.validate(form.emergencyContactPhone(), result);
        allergies.validate(form.allergies(), result);
        if (form.phone() != null && !form.phone().isBlank()
                && PhoneNumber.normalise(form.phone()).equals(PhoneNumber.normalise(form.emergencyContactPhone()))) {
            result.add(Messages.get("patient-validator.emergency-contact-phone-must-be"));
        }
        return result;
    }
}
