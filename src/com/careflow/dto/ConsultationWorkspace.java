package com.careflow.dto;

import com.careflow.model.Consultation;
import com.careflow.model.Patient;
import com.careflow.model.Prescription;

import java.util.List;

/** Everything the doctor's consultation screen shows about the visit in progress. */
public record ConsultationWorkspace(
        Consultation consultation,
        Patient patient,
        int patientAge,
        String departmentName,
        List<Consultation> previousVisits,
        Prescription prescription) {
}
