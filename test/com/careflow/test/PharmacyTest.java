package com.careflow.test;

import com.careflow.dto.MedicationForm;
import com.careflow.dto.PrescriptionLine;
import com.careflow.dto.PrescriptionView;
import com.careflow.model.Doctor;
import com.careflow.model.PrescriptionStatus;
import com.careflow.model.Priority;
import com.careflow.model.StockLevel;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/** Inventory and dispensing rules. */
public class PharmacyTest {

    private final Fixture f = new Fixture().signIn("admin");
    private final Doctor ahmed = f.doctorNamed("Ahmed");

    public PharmacyTest() {
        f.signIn("pharmacist");
    }

    private String id(String name) {
        return f.hospital.medications(name).get().get(0).id();
    }

    /** Runs a visit that ends with a prescription for the given lines and returns it as the pharmacist sees it. */
    private PrescriptionView prescribed(List<PrescriptionLine> lines) {
        f.signIn("reception");
        String appointmentId = f.hospital.appointments(f.today(), f.today(), ahmed.id()).get().get(0).appointment().id();
        Check.ok(f.hospital.checkIn(appointmentId, Priority.NORMAL));
        f.signIn("ahmed.hassan");
        var entry = Check.ok(f.hospital.callNext(ahmed.id()));
        var visit = Check.ok(f.hospital.startConsultation(entry.id()));
        Check.ok(f.hospital.saveConsultation(visit.id(), new com.careflow.dto.ConsultationForm("Cough",
                com.careflow.dto.VitalsInput.EMPTY, "Bronchitis", "")));
        Check.ok(f.hospital.prescribe(visit.id(), lines));
        Check.ok(f.hospital.completeConsultation(visit.id()));
        f.signIn("pharmacist");
        return f.hospital.pendingPrescriptions().get().get(0);
    }

    private int stock(String name) {
        return f.hospital.medications(name).get().get(0).stock();
    }

    @Test
    public void dispensingReducesStockAndMarksThePrescription() {
        PrescriptionView rx = prescribed(List.of(new PrescriptionLine(id("Paracetamol"), "500mg", 3, 5, "", 15)));
        var done = Check.ok(f.hospital.dispense(rx.prescription().id(), Map.of(id("Paracetamol"), 15)));
        Check.equal(PrescriptionStatus.DISPENSED, done.status());
        Check.equal(225, stock("Paracetamol"));
        Check.equal(0, f.hospital.pendingPrescriptions().get().size());
    }

    @Test
    public void dispensedMedicationIsBilled() {
        PrescriptionView rx = prescribed(List.of(new PrescriptionLine(id("Paracetamol"), "500mg", 3, 5, "", 15)));
        Check.ok(f.hospital.dispense(rx.prescription().id(), Map.of(id("Paracetamol"), 15)));
        f.signIn("accountant");
        // consultation 400 + 15 x 12
        Check.equal(new BigDecimal("580.00"), f.hospital.invoices(null, "Sara").get().get(0).totals().total());
    }

    @Test
    public void outOfStockMedicationCannotBeDispensed() {
        PrescriptionView rx = prescribed(List.of(new PrescriptionLine(id("Metformin"), "850mg", 2, 10, "", 20)));
        Check.that(f.hospital.dispense(rx.prescription().id(), Map.of(id("Metformin"), 20)).isFailure(), "stock is zero");
        Check.equal(0, stock("Metformin"));
        Check.equal(1, f.hospital.pendingPrescriptions().get().size());
    }

    @Test
    public void cannotDispenseMoreThanPrescribed() {
        PrescriptionView rx = prescribed(List.of(new PrescriptionLine(id("Paracetamol"), "500mg", 3, 5, "", 15)));
        Check.that(f.hospital.dispense(rx.prescription().id(), Map.of(id("Paracetamol"), 16)).isFailure(), "more than prescribed");
        Check.equal(240, stock("Paracetamol"));
    }

    @Test
    public void partialDispensingKeepsThePrescriptionOpen() {
        PrescriptionView rx = prescribed(List.of(new PrescriptionLine(id("Paracetamol"), "500mg", 3, 5, "", 15)));
        var partial = Check.ok(f.hospital.dispense(rx.prescription().id(), Map.of(id("Paracetamol"), 10)));
        Check.equal(PrescriptionStatus.PARTIALLY_DISPENSED, partial.status());
        Check.equal(1, f.hospital.pendingPrescriptions().get().size());
    }

    @Test
    public void rejectedPrescriptionNeedsAReasonAndLeavesStockAlone() {
        PrescriptionView rx = prescribed(List.of(new PrescriptionLine(id("Paracetamol"), "500mg", 3, 5, "", 15)));
        Check.that(f.hospital.rejectPrescription(rx.prescription().id(), "").isFailure(), "reason required");
        Check.equal(PrescriptionStatus.REJECTED, Check.ok(f.hospital.rejectPrescription(rx.prescription().id(), "Allergy")).status());
        Check.equal(240, stock("Paracetamol"));
    }

    @Test
    public void addStockBoundaries() {
        String id = id("Paracetamol");
        Check.that(f.hospital.addStock(id, 0).isFailure(), "zero");
        Check.that(f.hospital.addStock(id, -5).isFailure(), "negative");
        Check.ok(f.hospital.addStock(id, 10));
        Check.equal(250, stock("Paracetamol"));
    }

    @Test
    public void medicationFormIsValidated() {
        Check.that(f.hospital.addMedication(new MedicationForm("", "Analgesic", 10, 5, new BigDecimal("10"))).isFailure(), "blank name");
        Check.that(f.hospital.addMedication(new MedicationForm("Aspirin 75mg", "Cardio", -1, 5, new BigDecimal("10"))).isFailure(), "negative stock");
        Check.that(f.hospital.addMedication(new MedicationForm("Aspirin 75mg", "Cardio", 10, 5, new BigDecimal("0"))).isFailure(), "zero price");
        Check.ok(f.hospital.addMedication(new MedicationForm("Aspirin 75mg", "Cardio", 10, 5, new BigDecimal("10"))));
    }

    @Test
    public void stockLevelsFollowTheReorderThreshold() {
        Check.equal(StockLevel.OUT_OF_STOCK, f.hospital.medications("Metformin").get().get(0).level());
        Check.equal(StockLevel.LOW_STOCK, f.hospital.medications("Ibuprofen").get().get(0).level());
        Check.equal(StockLevel.IN_STOCK, f.hospital.medications("Paracetamol").get().get(0).level());
    }
}
