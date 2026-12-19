package com.careflow.facade;

import com.careflow.dto.MedicationForm;
import com.careflow.dto.PrescriptionView;
import com.careflow.model.Medication;
import com.careflow.model.Prescription;
import com.careflow.security.Permission;
import com.careflow.security.Requires;
import com.careflow.util.Result;
import java.util.List;
import java.util.Map;

/** Medication catalogue, inventory and dispensing. */
public interface PharmacyOperations {

    @Requires(Permission.MEDICATION_LOOKUP)
    Result<List<Medication>> medications(String query);

    @Requires(Permission.PHARMACY_VIEW)
    Result<List<PrescriptionView>> pendingPrescriptions();

    @Requires(Permission.INVENTORY_MANAGE)
    Result<Medication> addMedication(MedicationForm form);

    @Requires(Permission.INVENTORY_MANAGE)
    Result<Medication> updateMedication(String medicationId, MedicationForm form);

    @Requires(Permission.INVENTORY_MANAGE)
    Result<Medication> addStock(String medicationId, Integer quantity);

    @Requires(Permission.PHARMACY_DISPENSE)
    Result<Prescription> dispense(String prescriptionId, Map<String, Integer> quantities);

    @Requires(Permission.PHARMACY_DISPENSE)
    Result<Prescription> rejectPrescription(String prescriptionId, String reason);
}
