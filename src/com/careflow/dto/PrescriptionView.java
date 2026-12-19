package com.careflow.dto;

import com.careflow.model.Prescription;

import java.util.List;

public record PrescriptionView(Prescription prescription, String patientName, String doctorName, List<LineAvailability> lines) {
}
