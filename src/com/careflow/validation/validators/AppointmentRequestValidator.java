package com.careflow.validation.validators;

import com.careflow.dto.AppointmentRequest;
import com.careflow.validation.FieldCheck;
import com.careflow.validation.ValidationResult;
import com.careflow.validation.Validator;
import com.careflow.validation.rules.MaxLength;
import com.careflow.validation.rules.NotBlank;
import com.careflow.validation.rules.NotNull;

import java.time.LocalDate;
import java.time.LocalTime;

/** Checks that the request is complete. Whether the slot can actually be booked is decided by the booking rule chain. */
public final class AppointmentRequestValidator implements Validator<AppointmentRequest> {

    private final FieldCheck<String> patient = FieldCheck.of("Patient", new NotBlank());
    private final FieldCheck<String> doctor = FieldCheck.of("Doctor", new NotBlank());
    private final FieldCheck<LocalDate> date = FieldCheck.of("Date", new NotNull());
    private final FieldCheck<LocalTime> time = FieldCheck.of("Time", new NotNull());
    private final FieldCheck<String> reason = FieldCheck.of("Reason for visit", new MaxLength(200));

    @Override
    public ValidationResult validate(AppointmentRequest request) {
        ValidationResult result = new ValidationResult();
        patient.validate(request.patientId(), result);
        doctor.validate(request.doctorId(), result);
        date.validate(request.date(), result);
        time.validate(request.time(), result);
        reason.validate(request.reason(), result);
        return result;
    }
}
