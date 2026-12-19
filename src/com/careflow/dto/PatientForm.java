package com.careflow.dto;

import java.time.LocalDate;

/** Data typed into the patient form, before it has been validated. */
public record PatientForm(
        String fullName,
        String phone,
        String address,
        LocalDate dateOfBirth,
        String emergencyContactName,
        String emergencyContactPhone,
        String allergies) {
}
