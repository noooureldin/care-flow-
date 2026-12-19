package com.careflow.repository;

import com.careflow.util.Messages;
import com.careflow.model.Identifiable;

import java.util.ArrayList;
import java.util.List;

/**
 * Runs once after loading. A data file edited or copied in from elsewhere can
 * hold rows that point at records that do not exist (an appointment for a
 * deleted patient, say). Such rows would fail later, in the middle of some
 * screen, so they are dropped here and reported instead. Parents are checked
 * before children, so dropping a parent also drops what hung from it.
 */
public final class IntegrityCheck {

    private final PatientRepository patients;
    private final DepartmentRepository departments;
    private final DoctorRepository doctors;
    private final AppointmentRepository appointments;
    private final QueueRepository queue;
    private final ConsultationRepository consultations;
    private final PrescriptionRepository prescriptions;
    private final InvoiceRepository invoices;

    public IntegrityCheck(PatientRepository patients, DepartmentRepository departments, DoctorRepository doctors,
                          AppointmentRepository appointments, QueueRepository queue,
                          ConsultationRepository consultations, PrescriptionRepository prescriptions,
                          InvoiceRepository invoices) {
        this.patients = patients;
        this.departments = departments;
        this.doctors = doctors;
        this.appointments = appointments;
        this.queue = queue;
        this.consultations = consultations;
        this.prescriptions = prescriptions;
        this.invoices = invoices;
    }

    /** @return one warning per table that lost rows */
    public List<String> dropOrphans() {
        List<String> warnings = new ArrayList<>();
        drop(warnings, doctors, d -> !departments.exists(d.departmentId()));
        drop(warnings, appointments, a -> !patients.exists(a.patientId()) || !doctors.exists(a.doctorId()));
        drop(warnings, queue, q -> !appointments.exists(q.appointmentId()));
        drop(warnings, consultations, c -> !appointments.exists(c.appointmentId()));
        drop(warnings, prescriptions, p -> !consultations.exists(p.consultationId()));
        drop(warnings, invoices, i -> !patients.exists(i.patientId()));
        return warnings;
    }

    private static <T extends Identifiable> void drop(List<String> warnings, CsvRepository<T> table,
                                                      java.util.function.Predicate<T> orphan) {
        int removed = table.removeIf(orphan);
        if (removed > 0) {
            warnings.add(Messages.get("integrity-check.row-s-skipped-because-they", table.tableName(), removed));
        }
    }
}
