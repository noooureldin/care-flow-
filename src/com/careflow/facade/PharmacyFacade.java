package com.careflow.facade;

import com.careflow.dto.MedicationForm;
import com.careflow.dto.PrescriptionView;
import com.careflow.model.Medication;
import com.careflow.model.Prescription;
import com.careflow.service.DispensingService;
import com.careflow.service.InventoryService;
import com.careflow.service.PharmacyQueryService;
import com.careflow.util.Result;
import java.util.List;
import java.util.Map;

/** The pharmacy operations: hands each request to the service that owns it. */
final class PharmacyFacade implements PharmacyOperations {

    private final DispensingService dispensing;
    private final InventoryService inventory;
    private final PharmacyQueryService pharmacyQuery;

    PharmacyFacade(DispensingService dispensing, InventoryService inventory, PharmacyQueryService pharmacyQuery) {
        this.dispensing = dispensing;
        this.inventory = inventory;
        this.pharmacyQuery = pharmacyQuery;
    }

    @Override
    public Result<List<Medication>> medications(String query) {
        return Result.ok(inventory.list(query));
    }

    @Override
    public Result<List<PrescriptionView>> pendingPrescriptions() {
        return Result.ok(pharmacyQuery.pending());
    }

    @Override
    public Result<Medication> addMedication(MedicationForm form) {
        return inventory.add(form);
    }

    @Override
    public Result<Medication> updateMedication(String medicationId, MedicationForm form) {
        return inventory.update(medicationId, form);
    }

    @Override
    public Result<Medication> addStock(String medicationId, Integer quantity) {
        return inventory.addStock(medicationId, quantity);
    }

    @Override
    public Result<Prescription> dispense(String prescriptionId, Map<String, Integer> quantities) {
        return dispensing.dispense(prescriptionId, quantities);
    }

    @Override
    public Result<Prescription> rejectPrescription(String prescriptionId, String reason) {
        return dispensing.reject(prescriptionId, reason);
    }
}
