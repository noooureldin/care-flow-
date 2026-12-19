package com.careflow.facade;

import com.careflow.dto.PatientForm;
import com.careflow.dto.PatientHistory;
import com.careflow.model.Patient;
import com.careflow.service.PatientHistoryService;
import com.careflow.service.PatientRegistrationService;
import com.careflow.service.PatientSearchService;
import com.careflow.util.Result;
import java.util.List;

/** The patients operations: hands each request to the service that owns it. */
final class PatientFacade implements PatientOperations {

    private final PatientHistoryService patientHistory;
    private final PatientRegistrationService patientRegistration;
    private final PatientSearchService patientSearch;

    PatientFacade(PatientHistoryService patientHistory, PatientRegistrationService patientRegistration, PatientSearchService patientSearch) {
        this.patientHistory = patientHistory;
        this.patientRegistration = patientRegistration;
        this.patientSearch = patientSearch;
    }

    @Override
    public Result<Patient> registerPatient(PatientForm form) {
        return patientRegistration.register(form);
    }

    @Override
    public Result<Patient> updatePatient(String patientId, PatientForm form) {
        return patientRegistration.update(patientId, form);
    }

    @Override
    public Result<Patient> setPatientActive(String patientId, boolean active) {
        return patientRegistration.setActive(patientId, active);
    }

    @Override
    public Result<List<Patient>> searchPatients(String query, boolean includeInactive) {
        return Result.ok(patientSearch.search(query, includeInactive));
    }

    @Override
    public Result<PatientHistory> patientHistory(String patientId) {
        return patientHistory.historyOf(patientId);
    }
}
