package com.careflow.repository;

import com.careflow.model.Patient;

import java.time.LocalDate;
import java.util.Optional;

public final class PatientRepository extends CsvRepository<Patient> {

    public PatientRepository() {
        super("patients", "P-", 1001, 4);
    }

    @Override
    protected String[] header() {
        return new String[]{"id", "fullName", "phone", "address", "dateOfBirth", "emergencyContactName",
                "emergencyContactPhone", "allergies", "active", "registeredOn"};
    }

    @Override
    protected String[] toRow(Patient p) {
        return Row.of(p.id(), p.fullName(), p.phone(), p.address(), p.dateOfBirth(), p.emergencyContactName(),
                p.emergencyContactPhone(), p.allergies(), p.active(), p.registeredOn());
    }

    @Override
    protected Patient fromRow(Row r) {
        return new Patient(r.text(0), r.text(1), r.text(2), r.text(3), r.date(4), r.text(5), r.text(6),
                r.text(7), r.flag(8), r.date(9));
    }

    /** A patient with the same name and date of birth (ignoring case and spacing), other than {@code exceptId}. */
    public Optional<Patient> findSamePerson(String fullName, LocalDate dateOfBirth, String exceptId) {
        String wanted = normalise(fullName);
        return find(p -> !p.id().equals(exceptId)
                && p.dateOfBirth().equals(dateOfBirth)
                && normalise(p.fullName()).equals(wanted)).stream().findFirst();
    }

    private static String normalise(String name) {
        return name.trim().replaceAll("\\s+", " ").toLowerCase();
    }
}
