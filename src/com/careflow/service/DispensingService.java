package com.careflow.service;

import com.careflow.util.Messages;
import com.careflow.event.EventType;
import com.careflow.model.ActivityKind;
import com.careflow.model.Consultation;
import com.careflow.model.InvoiceItem;
import com.careflow.model.ItemType;
import com.careflow.model.Medication;
import com.careflow.model.Prescription;
import com.careflow.model.PrescriptionItem;
import com.careflow.model.PrescriptionStatus;
import com.careflow.repository.ConsultationRepository;
import com.careflow.repository.MedicationRepository;
import com.careflow.repository.PrescriptionRepository;
import com.careflow.util.DisplayNames;
import com.careflow.util.Result;
import com.careflow.validation.ValidationResult;
import com.careflow.validation.Validator;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Hands medication out. Stock, prescription progress and the invoice change
 * together in one unit of work, so a failure half-way leaves everything untouched.
 */
public final class DispensingService {

    private final PrescriptionRepository prescriptions;
    private final ConsultationRepository consultations;
    private final MedicationRepository medications;
    private final InvoiceService invoices;
    private final Validator<String> reasonValidator;
    private final ViewAssembler views;
    private final UnitOfWork work;
    private final ActivityLog log;

    public DispensingService(PrescriptionRepository prescriptions, ConsultationRepository consultations,
                             MedicationRepository medications, InvoiceService invoices,
                             Validator<String> reasonValidator, ViewAssembler views, UnitOfWork work, ActivityLog log) {
        this.prescriptions = prescriptions;
        this.consultations = consultations;
        this.medications = medications;
        this.invoices = invoices;
        this.reasonValidator = reasonValidator;
        this.views = views;
        this.work = work;
        this.log = log;
    }

    /**
     * @param quantities units to hand out per medication id; null means "as much as stock allows".
     *                   Asking for more than the prescription or the stock is refused.
     */
    public Result<Prescription> dispense(String prescriptionId, Map<String, Integer> quantities) {
        return work.run(() -> prescriptions.require(prescriptionId, "prescription").flatMap(prescription -> {
            if (!prescription.status().awaitsDispensing()) {
                return Result.fail(Messages.get("dispensing-service.this-prescription-is-and-cannot", prescription.status().label().toLowerCase()));
            }
            boolean visitDone = consultations.findById(prescription.consultationId()).map(Consultation::isCompleted).orElse(false);
            if (!visitDone) {
                return Result.fail(Messages.get("dispensing-service.the-doctor-has-not-completed"));
            }

            List<PrescriptionItem> updatedItems = new ArrayList<>();
            List<InvoiceItem> charges = new ArrayList<>();
            int handedOut = 0;
            for (PrescriptionItem item : prescription.items()) {
                Medication medication = medications.findById(item.medicationId()).orElse(null);
                if (medication == null) {
                    return Result.fail(Messages.get("dispensing-service.is-no-longer-in-the", item.medicationName()));
                }
                int wanted = quantities == null
                        ? Math.min(item.remaining(), medication.stock())
                        : quantities.getOrDefault(item.medicationId(), 0);
                if (wanted < 0) {
                    return Result.fail(Messages.get("dispensing-service.quantity-for-cannot-be-negative", item.medicationName()));
                }
                if (wanted > item.remaining()) {
                    return Result.fail(Messages.get("dispensing-service.only-x-remain-to-be", item.remaining(), item.medicationName()));
                }
                if (wanted > medication.stock()) {
                    return Result.fail(Messages.get("dispensing-service.cannot-dispense-x-only-in", wanted, item.medicationName(), medication.stock()));
                }
                if (wanted > 0) {
                    medications.save(medication.withStock(medication.stock() - wanted));
                    charges.add(new InvoiceItem(ItemType.MEDICATION, medication.name(), wanted, medication.unitPrice()));
                    handedOut += wanted;
                }
                updatedItems.add(item.withDispensed(item.dispensed() + wanted));
            }
            if (handedOut == 0) {
                return Result.fail(Messages.get("dispensing-service.nothing-can-be-dispensed-the"));
            }
            Prescription draft = prescription.withItems(updatedItems, PrescriptionStatus.PENDING);
            PrescriptionStatus status = draft.fullyDispensed() ? PrescriptionStatus.DISPENSED : PrescriptionStatus.PARTIALLY_DISPENSED;
            Prescription updated = prescription.withItems(updatedItems, status);
            prescriptions.save(updated);
            Consultation consultation = consultations.findById(prescription.consultationId()).orElseThrow();
            invoices.addMedicationCharges(consultation.appointmentId(), prescription.patientId(), charges);
            log.record(ActivityKind.PHARMACY, "Prescription " + (status == PrescriptionStatus.DISPENSED ? "dispensed" : "partially dispensed")
                    + ": " + views.patientName(prescription.patientId()));
            return Result.ok(updated);
        }), EventType.PHARMACY, EventType.BILLING);
    }

    /** Refuses a prescription that has not been touched yet (for example an unsafe or unavailable item). */
    public Result<Prescription> reject(String prescriptionId, String reason) {
        ValidationResult check = reasonValidator.validate(reason);
        if (!check.isValid()) {
            return check.toFailure();
        }
        return work.run(() -> prescriptions.require(prescriptionId, "prescription").flatMap(prescription -> {
            if (prescription.status() != PrescriptionStatus.PENDING) {
                return Result.fail(Messages.get("dispensing-service.only-a-pending-prescription-can", prescription.status().label().toLowerCase()));
            }
            Prescription rejected = prescription.rejected(DisplayNames.clean(reason));
            prescriptions.save(rejected);
            log.record(ActivityKind.PHARMACY, "Prescription rejected: " + views.patientName(prescription.patientId()));
            return Result.ok(rejected);
        }), EventType.PHARMACY);
    }
}
