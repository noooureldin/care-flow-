package com.careflow.model;

import com.careflow.validation.FieldCheck;
import com.careflow.validation.rules.MaxLength;
import com.careflow.validation.rules.MinLength;
import com.careflow.validation.rules.NotBlank;
import com.careflow.validation.rules.PersonName;

import java.math.BigDecimal;
import java.util.Objects;

public record Doctor(
        String id,
        String fullName,
        String specialty,
        String departmentId,
        WorkingSchedule schedule,
        BigDecimal fee,
        boolean active) implements Identifiable {

    public static final FieldCheck<String> NAME =
            FieldCheck.of("Doctor name", new NotBlank(), new MinLength(3), new MaxLength(80), new PersonName());

    public Doctor {
        Objects.requireNonNull(id, "id");
        NAME.require(fullName);
        Objects.requireNonNull(departmentId, "departmentId");
        Objects.requireNonNull(schedule, "schedule");
        Invariant.notNegative(Objects.requireNonNull(fee, "fee"), "Fee");
        specialty = specialty == null ? "" : specialty;
    }

    public Doctor withActive(boolean value) {
        return new Doctor(id, fullName, specialty, departmentId, schedule, fee, value);
    }
}
