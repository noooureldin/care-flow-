package com.careflow.dto;

import com.careflow.model.Consultation;
import com.careflow.model.Patient;
import com.careflow.model.Prescription;

import java.util.List;

public record PatientHistory(
        Patient patient,
        List<AppointmentView> appointments,
        List<Consultation> consultations,
        List<Prescription> prescriptions,
        List<InvoiceView> invoices) {
}
