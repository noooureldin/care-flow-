package com.careflow.test;

import com.careflow.dto.ConsultationForm;
import com.careflow.dto.InvoiceView;
import com.careflow.dto.PrescriptionLine;
import com.careflow.dto.TestForm;
import com.careflow.dto.VitalsInput;
import com.careflow.model.AppointmentStatus;
import com.careflow.model.Consultation;
import com.careflow.model.Doctor;
import com.careflow.model.InvoiceStatus;
import com.careflow.model.Medication;
import com.careflow.model.PaymentMethod;
import com.careflow.model.Priority;
import com.careflow.model.QueueEntry;

import java.math.BigDecimal;
import java.util.List;

/** The whole patient journey from check-in to payment, plus the rules around consultations. */
public class ClinicalFlowTest {

    private final Fixture f = new Fixture().signIn("reception");
    private final Doctor ahmed = f.doctorNamed("Ahmed");

    private Consultation startVisit() {
        String appointmentId = f.hospital.appointments(f.today(), f.today(), ahmed.id()).get().stream()
                .filter(v -> v.appointment().patientId().equals("P-1001")).findFirst().orElseThrow().appointment().id();
        Check.ok(f.hospital.checkIn(appointmentId, Priority.NORMAL));
        f.signIn("ahmed.hassan");
        QueueEntry called = Check.ok(f.hospital.callNext(ahmed.id()));
        return Check.ok(f.hospital.startConsultation(called.id()));
    }

    private static ConsultationForm record(String diagnosis) {
        return new ConsultationForm("Chest pain", new VitalsInput("130/85", "78", "36.8", "98"), diagnosis, "Follow up in a week");
    }

    private String paracetamolId() {
        return f.hospital.medications("Paracetamol").get().get(0).id();
    }

    @Test
    public void fullJourneyFromCheckInToPayment() {
        Consultation visit = startVisit();
        Check.ok(f.hospital.saveConsultation(visit.id(), record("Stable angina")));
        Check.ok(f.hospital.requestTest(visit.id(), new TestForm("ECG", new BigDecimal("150"))));
        Check.ok(f.hospital.prescribe(visit.id(), List.of(new PrescriptionLine(paracetamolId(), "500mg", 3, 5, "After meals", 15))));
        Check.ok(f.hospital.completeConsultation(visit.id()));

        f.signIn("accountant");
        InvoiceView invoice = f.hospital.invoices(null, "Sara").get().get(0);
        Check.equal(new BigDecimal("550.00"), invoice.totals().total());   // fee 400 + ECG 150
        Check.ok(f.hospital.recordPayment(invoice.invoice().id(), new BigDecimal("200"), PaymentMethod.CASH));
        Check.equal(InvoiceStatus.PARTIALLY_PAID, f.hospital.invoice(invoice.invoice().id()).get().totals().status());
        Check.rejected(f.hospital.recordPayment(invoice.invoice().id(), new BigDecimal("1000"), PaymentMethod.CASH), "remaining");
        Check.ok(f.hospital.recordPayment(invoice.invoice().id(), new BigDecimal("350"), PaymentMethod.CARD));
        Check.equal(InvoiceStatus.PAID, f.hospital.invoice(invoice.invoice().id()).get().totals().status());
        Check.that(f.hospital.recordPayment(invoice.invoice().id(), new BigDecimal("1"), PaymentMethod.CASH).isFailure(),
                "a paid invoice accepts no more payments");
    }

    @Test
    public void completingUpdatesAppointmentStatus() {
        Consultation visit = startVisit();
        Check.ok(f.hospital.saveConsultation(visit.id(), record("Stable angina")));
        Check.ok(f.hospital.completeConsultation(visit.id()));
        var status = f.hospital.appointments(f.today(), f.today(), ahmed.id()).get().stream()
                .filter(v -> v.appointment().patientId().equals("P-1001")).findFirst().orElseThrow().appointment().status();
        Check.equal(AppointmentStatus.COMPLETED, status);
    }

    @Test
    public void badVitalsAreRefusedAndNothingIsSaved() {
        Consultation visit = startVisit();
        Check.ok(f.hospital.saveConsultation(visit.id(), record("Stable angina")));
        var bad = new ConsultationForm("Chest pain", new VitalsInput("130/85", "-5", "36.8", "98"), "Changed", "");
        Check.that(f.hospital.saveConsultation(visit.id(), bad).isFailure(), "negative heart rate");
        Check.equal("Stable angina", f.hospital.openConsultation(ahmed.id()).get().get().consultation().diagnosis());
    }

    @Test
    public void completedConsultationCannotBeChanged() {
        Consultation visit = startVisit();
        Check.ok(f.hospital.saveConsultation(visit.id(), record("Stable angina")));
        Check.ok(f.hospital.completeConsultation(visit.id()));
        Check.that(f.hospital.saveConsultation(visit.id(), record("Other")).isFailure(), "edit after completion");
        Check.that(f.hospital.requestTest(visit.id(), new TestForm("X-ray", new BigDecimal("100"))).isFailure(), "test after completion");
        Check.that(f.hospital.completeConsultation(visit.id()).isFailure(), "completing twice");
    }

    @Test
    public void testPriceMustBePositive() {
        Consultation visit = startVisit();
        Check.that(f.hospital.requestTest(visit.id(), new TestForm("ECG", new BigDecimal("-1"))).isFailure(), "negative price");
        Check.that(f.hospital.requestTest(visit.id(), new TestForm("ECG", new BigDecimal("100001"))).isFailure(), "price above the limit");
        Check.ok(f.hospital.requestTest(visit.id(), new TestForm("Home visit swab", BigDecimal.ZERO)));
        Check.that(f.hospital.requestTest(visit.id(), new TestForm("", new BigDecimal("50"))).isFailure(), "blank name");
    }

    @Test
    public void prescriptionNeedsAtLeastOneValidLine() {
        Consultation visit = startVisit();
        Check.rejected(f.hospital.prescribe(visit.id(), List.of()), "at least one");
        Check.that(f.hospital.prescribe(visit.id(), List.of(new PrescriptionLine(paracetamolId(), "500mg", 3, 5, "", 0))).isFailure(),
                "zero quantity");
        Check.that(f.hospital.prescribe(visit.id(), List.of(
                new PrescriptionLine(paracetamolId(), "500mg", 3, 5, "", 10),
                new PrescriptionLine(paracetamolId(), "500mg", 3, 5, "", 10))).isFailure(), "same medication twice");
    }

    @Test
    public void startingAnUncalledPatientIsRefused() {
        String appointmentId = f.hospital.appointments(f.today(), f.today(), ahmed.id()).get().get(0).appointment().id();
        QueueEntry waiting = Check.ok(f.hospital.checkIn(appointmentId, null));
        f.signIn("ahmed.hassan");
        Check.that(f.hospital.startConsultation(waiting.id()).isFailure(), "patient has not been called");
    }

    @Test
    public void prescriptionReachesThePharmacyOnlyAfterTheVisitIsCompleted() {
        Consultation visit = startVisit();
        Check.ok(f.hospital.saveConsultation(visit.id(), record("Stable angina")));
        Check.ok(f.hospital.prescribe(visit.id(), List.of(new PrescriptionLine(paracetamolId(), "500mg", 3, 5, "", 15))));
        f.signIn("pharmacist");
        Check.equal(0, f.hospital.pendingPrescriptions().get().size());
        f.signIn("ahmed.hassan");
        Check.ok(f.hospital.completeConsultation(visit.id()));
        f.signIn("pharmacist");
        Check.equal(1, f.hospital.pendingPrescriptions().get().size());
    }

    @Test
    public void rollbackWhenCompletionCannotBeSaved() {
        Consultation visit = startVisit();
        Check.ok(f.hospital.saveConsultation(visit.id(), record("Stable angina")));
        f.storage.failWrites = true;
        Check.that(f.hospital.completeConsultation(visit.id()).isFailure(), "the disk fails");
        f.storage.failWrites = false;
        Check.that(!f.hospital.openConsultation(ahmed.id()).get().get().consultation().isCompleted(), "still open");
        f.signIn("accountant");
        Check.equal(0, f.hospital.invoices(null, "Sara").get().size());
        f.signIn("pharmacist");
        Medication unchanged = f.hospital.medications("Paracetamol").get().get(0);
        Check.equal(240, unchanged.stock());
    }
}
