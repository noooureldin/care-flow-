package com.careflow.service;

import com.careflow.model.Patient;
import com.careflow.repository.PatientRepository;
import com.careflow.validation.rules.PhoneNumber;

import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/** Read-only lookups of patients by id, name or phone number. */
public final class PatientSearchService {

    private final PatientRepository patients;

    public PatientSearchService(PatientRepository patients) {
        this.patients = patients;
    }

    public Optional<Patient> find(String patientId) {
        return patients.findById(patientId);
    }

    /** Matches the query against id, name and phone digits; a blank query lists everyone. */
    public List<Patient> search(String query, boolean includeInactive) {
        String text = query == null ? "" : query.trim().toLowerCase(Locale.ROOT);
        String digits = PhoneNumber.normalise(text).replace("+", "");
        boolean phoneSearch = digits.length() >= 3 && digits.chars().allMatch(Character::isDigit);
        List<Patient> found = patients.find(p -> (includeInactive || p.active())
                && (text.isEmpty()
                || p.id().toLowerCase(Locale.ROOT).contains(text)
                || p.fullName().toLowerCase(Locale.ROOT).contains(text)
                || (phoneSearch && PhoneNumber.normalise(p.phone()).contains(digits))));
        found.sort(Comparator.comparing(Patient::id));
        return found;
    }
}
