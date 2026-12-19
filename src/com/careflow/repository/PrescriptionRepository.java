package com.careflow.repository;

import com.careflow.model.Prescription;
import com.careflow.model.PrescriptionItem;
import com.careflow.model.PrescriptionStatus;
import com.careflow.util.Csv;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

public final class PrescriptionRepository extends CsvRepository<Prescription> {

    public PrescriptionRepository() {
        super("prescriptions", "RX-", 1, 4);
    }

    @Override
    protected String[] header() {
        return new String[]{"id", "consultationId", "patientId", "doctorId", "createdAt", "status", "items", "note"};
    }

    @Override
    protected String[] toRow(Prescription p) {
        List<String[]> items = new ArrayList<>();
        for (PrescriptionItem i : p.items()) {
            items.add(Row.of(i.medicationId(), i.medicationName(), i.dosage(), i.timesPerDay(), i.durationDays(),
                    i.instructions(), i.quantity(), i.dispensed()));
        }
        return Row.of(p.id(), p.consultationId(), p.patientId(), p.doctorId(), p.createdAt(), p.status(),
                Csv.packRecords(items), p.note());
    }

    @Override
    protected Prescription fromRow(Row r) {
        List<PrescriptionItem> items = new ArrayList<>();
        for (Row i : r.nested(6)) {
            items.add(new PrescriptionItem(i.text(0), i.text(1), i.text(2), i.integer(3), i.integer(4),
                    i.text(5), i.integer(6), i.integer(7)));
        }
        return new Prescription(r.text(0), r.text(1), r.text(2), r.text(3), r.dateTime(4),
                r.choice(PrescriptionStatus.class, 5), items, r.text(7));
    }

    public Optional<Prescription> findByConsultation(String consultationId) {
        return find(p -> p.consultationId().equals(consultationId)).stream().findFirst();
    }

    public List<Prescription> findForPatient(String patientId) {
        List<Prescription> result = find(p -> p.patientId().equals(patientId));
        result.sort(Comparator.comparing(Prescription::createdAt).reversed());
        return result;
    }
}
