package com.careflow.model;

import com.careflow.validation.FieldCheck;
import com.careflow.validation.rules.MaxLength;
import com.careflow.validation.rules.MinLength;
import com.careflow.validation.rules.NotBlank;
import com.careflow.validation.rules.PersonName;
import com.careflow.validation.rules.PhoneNumber;

import java.time.LocalDate;
import java.time.Period;
import java.util.Objects;

public record Patient(
        String id,
        String fullName,
        String phone,
        String address,
        LocalDate dateOfBirth,
        String emergencyContactName,
        String emergencyContactPhone,
        String allergies,
        boolean active,
        LocalDate registeredOn) implements Identifiable {

    public static final FieldCheck<String> FULL_NAME =
            FieldCheck.of("Full name", new NotBlank(), new MinLength(3), new MaxLength(80), new PersonName());
    public static final FieldCheck<String> PHONE = FieldCheck.of("Phone number", new NotBlank(), new PhoneNumber());
    public static final FieldCheck<String> CONTACT_NAME =
            FieldCheck.of("Emergency contact name", new NotBlank(), new MinLength(3), new MaxLength(80), new PersonName());
    public static final FieldCheck<String> CONTACT_PHONE =
            FieldCheck.of("Emergency contact phone", new NotBlank(), new PhoneNumber());

    /** The oldest age a patient record may show; the form validator uses the same limit. */
    public static final int MAX_AGE_YEARS = 130;

    public Patient {
        Objects.requireNonNull(id, "id");
        FULL_NAME.require(fullName);
        PHONE.require(phone);
        CONTACT_NAME.require(emergencyContactName);
        CONTACT_PHONE.require(emergencyContactPhone);
        Objects.requireNonNull(dateOfBirth, "dateOfBirth");
        Objects.requireNonNull(registeredOn, "registeredOn");
        if (dateOfBirth.isAfter(registeredOn)
                || dateOfBirth.isBefore(registeredOn.minusYears(MAX_AGE_YEARS + 1L))) {
            throw new IllegalArgumentException("Date of birth is outside the possible range");
        }
        address = address == null ? "" : address;
        allergies = allergies == null ? "" : allergies;
    }

    public int ageOn(LocalDate date) {
        return Period.between(dateOfBirth, date).getYears();
    }

    public Patient withActive(boolean value) {
        return new Patient(id, fullName, phone, address, dateOfBirth, emergencyContactName,
                emergencyContactPhone, allergies, value, registeredOn);
    }
}
