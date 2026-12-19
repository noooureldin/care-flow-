package com.careflow.facade;

/**
 * The single entry point the GUI uses (Facade pattern): one simple operation
 * per thing a user can do, hiding the dozens of service classes behind it.
 *
 * <p>The operations are grouped into small interfaces, one per area of the
 * hospital, so a class that only needs patients (a dialog, say) depends on
 * {@link PatientOperations} and nothing else. This interface is just their
 * union, which is what the facade implements and the screens receive.
 *
 * <p>Every operation that needs a right is annotated with {@link com.careflow.security.Requires}.
 * The {@link AccessControlProxy} reads those annotations, so the permission
 * rules are declared next to the operations and enforced in exactly one place.
 */
public interface HospitalOperations extends
        SessionOperations,
        ReportOperations,
        PatientOperations,
        StaffOperations,
        AppointmentOperations,
        QueueOperations,
        ConsultationOperations,
        PharmacyOperations,
        BillingOperations,
        AdministrationOperations {
}
