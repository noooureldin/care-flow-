package com.careflow.repository;

import com.careflow.model.Consultation;
import com.careflow.model.TestRequest;
import com.careflow.model.VitalSigns;
import com.careflow.util.Csv;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

public final class ConsultationRepository extends CsvRepository<Consultation> {

    public ConsultationRepository() {
        super("consultations", "C-", 1, 4);
    }

    @Override
    protected String[] header() {
        return new String[]{"id", "appointmentId", "patientId", "doctorId", "startedAt", "completedAt", "symptoms",
                "bloodPressure", "heartRate", "temperature", "oxygen", "diagnosis", "notes", "tests", "prescriptionId"};
    }

    @Override
    protected String[] toRow(Consultation c) {
        VitalSigns v = c.vitals();
        List<String[]> tests = new ArrayList<>();
        for (TestRequest t : c.tests()) {
            tests.add(Row.of(t.name(), t.price()));
        }
        return Row.of(c.id(), c.appointmentId(), c.patientId(), c.doctorId(), c.startedAt(), c.completedAt(),
                c.symptoms(), v.bloodPressure(), v.heartRate(), v.temperature(), v.oxygenSaturation(),
                c.diagnosis(), c.notes(), Csv.packRecords(tests), c.prescriptionId());
    }

    @Override
    protected Consultation fromRow(Row r) {
        VitalSigns vitals = new VitalSigns(r.text(7), r.optionalInteger(8), r.optionalDecimal(9), r.optionalInteger(10));
        List<TestRequest> tests = new ArrayList<>();
        for (Row t : r.nested(13)) {
            tests.add(new TestRequest(t.text(0), t.money(1)));
        }
        return new Consultation(r.text(0), r.text(1), r.text(2), r.text(3), r.dateTime(4), r.optionalDateTime(5),
                r.text(6), vitals, r.text(11), r.text(12), tests, r.text(14));
    }

    public Optional<Consultation> findByAppointment(String appointmentId) {
        return find(c -> c.appointmentId().equals(appointmentId)).stream().findFirst();
    }

    /** Completed visits of a patient, newest first. */
    public List<Consultation> findCompletedForPatient(String patientId) {
        List<Consultation> result = find(c -> c.patientId().equals(patientId) && c.isCompleted());
        result.sort(Comparator.comparing(Consultation::startedAt).reversed());
        return result;
    }

    public Optional<Consultation> findOpenForDoctor(String doctorId) {
        return find(c -> c.doctorId().equals(doctorId) && !c.isCompleted()).stream().findFirst();
    }
}
