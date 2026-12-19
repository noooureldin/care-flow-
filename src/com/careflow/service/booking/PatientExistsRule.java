package com.careflow.service.booking;

import com.careflow.util.Messages;
import com.careflow.repository.PatientRepository;

import java.util.Optional;

public final class PatientExistsRule extends BookingRule {

    private final PatientRepository patients;

    public PatientExistsRule(PatientRepository patients) {
        this.patients = patients;
    }

    @Override
    protected Optional<String> verify(BookingContext c) {
        return patients.findById(c.patientId()).isPresent()
                ? Optional.empty()
                : Optional.of(Messages.get("patient-exists-rule.the-patient-does-not-exist"));
    }
}
