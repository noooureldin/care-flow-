package com.careflow.facade;

import com.careflow.security.RolePolicy;
import com.careflow.security.Session;

import java.util.concurrent.locks.Lock;

/**
 * Builds the facade the screens use. Each area of the hospital has its own small
 * facade class holding only the services it needs; this class creates them and
 * puts the {@link AccessControlProxy} in front of all of them. It is the one
 * place that knows which classes make up the facade.
 */
public final class HospitalFacade {

    private HospitalFacade() {
    }

    public static HospitalOperations create(ServiceRegistry s, Session session, RolePolicy policy, Lock oneAtATime) {
        DoctorScopeGuard scope = new DoctorScopeGuard(session);
        return AccessControlProxy.protect(session, policy, oneAtATime,
                new SessionFacade(s.auth(), s.settings(), session, policy),
                new ReportFacade(s.dashboard(), s.exporter(), s.reports(), s.settings()),
                new PatientFacade(s.patientHistory(), s.patientRegistration(), s.patientSearch()),
                new StaffFacade(s.departmentService(), s.doctorService(), s.staff()),
                new AppointmentFacade(s.booking(), s.lifecycle(), s.schedule(), s.slots()),
                new QueueFacade(s.checkIn(), s.queueCall(), s.queueQuery(), scope),
                new ConsultationFacade(s.consultation(), s.consultationQuery(), s.prescribing(), s.queueQuery(),
                        s.tests(), scope),
                new PharmacyFacade(s.dispensing(), s.inventory(), s.pharmacyQuery()),
                new BillingFacade(s.billingQuery(), s.invoices(), s.payments(), session),
                new AdministrationFacade(s.settings(), s.users(), session));
    }
}
