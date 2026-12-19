package com.careflow.validation.validators;

import com.careflow.util.Messages;
import com.careflow.model.Doctor;
import com.careflow.dto.DoctorForm;
import com.careflow.validation.FieldCheck;
import com.careflow.validation.ValidationResult;
import com.careflow.validation.Validator;
import com.careflow.validation.rules.AmountBetween;
import com.careflow.validation.rules.IntBetween;
import com.careflow.validation.rules.MaxLength;
import com.careflow.validation.rules.NotBlank;
import com.careflow.validation.rules.NotEmpty;
import com.careflow.validation.rules.NotNull;

import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.Duration;
import java.time.LocalTime;
import java.util.Set;

public final class DoctorValidator implements Validator<DoctorForm> {

    private final FieldCheck<String> specialty = FieldCheck.of("Specialty", new MaxLength(60));
    private final FieldCheck<String> department = FieldCheck.of("Department", new NotBlank());
    private final FieldCheck<Set<DayOfWeek>> days = FieldCheck.of("Working day", new NotEmpty());
    private final FieldCheck<LocalTime> start = FieldCheck.of("Start time", new NotNull());
    private final FieldCheck<LocalTime> end = FieldCheck.of("End time", new NotNull());
    private final FieldCheck<Integer> slot = FieldCheck.of("Appointment length", new NotNull(), new IntBetween(5, 120));
    private final FieldCheck<BigDecimal> fee = FieldCheck.of("Consultation fee", new NotNull(), new AmountBetween(0, 100_000));

    @Override
    public ValidationResult validate(DoctorForm form) {
        ValidationResult result = new ValidationResult();
        Doctor.NAME.validate(form.fullName(), result);
        specialty.validate(form.specialty(), result);
        department.validate(form.departmentId(), result);
        days.validate(form.workingDays(), result);
        start.validate(form.workStart(), result);
        end.validate(form.workEnd(), result);
        slot.validate(form.slotMinutes(), result);
        fee.validate(form.fee(), result);
        if (form.workStart() != null && form.workEnd() != null) {
            if (!form.workStart().isBefore(form.workEnd())) {
                result.add(Messages.get("doctor-validator.working-hours-must-end-after"));
            } else if (form.slotMinutes() != null
                    && Duration.between(form.workStart(), form.workEnd()).toMinutes() < form.slotMinutes()) {
                result.add(Messages.get("doctor-validator.working-hours-are-shorter-than"));
            }
        }
        return result;
    }
}
