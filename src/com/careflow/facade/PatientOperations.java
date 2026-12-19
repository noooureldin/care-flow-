package com.careflow.facade;

import com.careflow.dto.PatientForm;
import com.careflow.dto.PatientHistory;
import com.careflow.model.Patient;
import com.careflow.security.Permission;
import com.careflow.security.Requires;
import com.careflow.util.Result;
import java.util.List;

/** Registering, finding and reading patients. */
public interface PatientOperations {

    @Requires(Permission.PATIENT_EDIT)
    Result<Patient> registerPatient(PatientForm form);

    @Requires(Permission.PATIENT_EDIT)
    Result<Patient> updatePatient(String patientId, PatientForm form);

    @Requires(Permission.PATIENT_EDIT)
    Result<Patient> setPatientActive(String patientId, boolean active);

    @Requires(Permission.PATIENT_VIEW)
    Result<List<Patient>> searchPatients(String query, boolean includeInactive);

    @Requires(Permission.PATIENT_VIEW)
    Result<PatientHistory> patientHistory(String patientId);
}
