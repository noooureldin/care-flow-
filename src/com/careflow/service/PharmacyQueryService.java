package com.careflow.service;

import com.careflow.util.Messages;
import com.careflow.dto.LineAvailability;
import com.careflow.dto.PrescriptionView;
import com.careflow.model.Consultation;
import com.careflow.model.Prescription;
import com.careflow.model.PrescriptionItem;
import com.careflow.repository.ConsultationRepository;
import com.careflow.repository.MedicationRepository;
import com.careflow.repository.PrescriptionRepository;
import com.careflow.util.Result;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** What the pharmacist sees: prescriptions waiting to be dispensed and what stock can cover. */
public final class PharmacyQueryService {

    private final PrescriptionRepository prescriptions;
    private final ConsultationRepository consultations;
    private final MedicationRepository medications;
    private final ViewAssembler views;

    public PharmacyQueryService(PrescriptionRepository prescriptions, ConsultationRepository consultations,
                                MedicationRepository medications, ViewAssembler views) {
        this.prescriptions = prescriptions;
        this.consultations = consultations;
        this.medications = medications;
        this.views = views;
    }

    /** Prescriptions of completed visits that still need dispensing, oldest first. */
    public List<PrescriptionView> pending() {
        List<Prescription> waiting = prescriptions.find(p -> p.status().awaitsDispensing()
                && consultations.findById(p.consultationId()).map(Consultation::isCompleted).orElse(false));
        waiting.sort(Comparator.comparing(Prescription::createdAt));
        List<PrescriptionView> result = new ArrayList<>();
        for (Prescription p : waiting) {
            result.add(viewOf(p));
        }
        return result;
    }

    public Result<PrescriptionView> find(String prescriptionId) {
        return prescriptions.findById(prescriptionId)
                .map(p -> Result.ok(viewOf(p)))
                .orElseGet(() -> Result.fail(Messages.get("pharmacy-query-service.the-prescription-does-not-exist")));
    }

    private PrescriptionView viewOf(Prescription prescription) {
        List<LineAvailability> lines = new ArrayList<>();
        for (PrescriptionItem item : prescription.items()) {
            int stock = medications.findById(item.medicationId()).map(m -> m.stock()).orElse(0);
            lines.add(new LineAvailability(item, stock, Math.min(stock, item.remaining())));
        }
        return new PrescriptionView(prescription, views.patientName(prescription.patientId()),
                views.doctorName(prescription.doctorId()), lines);
    }
}
