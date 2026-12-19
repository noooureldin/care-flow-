package com.careflow.service.booking;

import com.careflow.util.Messages;
import com.careflow.repository.PatientRepository;

import java.util.Optional;

public final class PatientActiveRule extends BookingRule {

    private final PatientRepository patients;

    public PatientActiveRule(PatientRepository patients) {
        this.patients = patients;
    }

    @Override
    protected Optional<String> verify(BookingContext c) {
        return patients.findById(c.patientId()).filter(p -> !p.active()).isPresent()
                ? Optional.of(Messages.get("patient-active-rule.this-patient-s-record-is"))
                : Optional.empty();
    }
}
