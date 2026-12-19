package com.careflow.service;

import com.careflow.dto.InvoiceView;
import com.careflow.dto.PatientHistory;
import com.careflow.repository.AppointmentRepository;
import com.careflow.repository.ConsultationRepository;
import com.careflow.repository.InvoiceRepository;
import com.careflow.repository.PatientRepository;
import com.careflow.repository.PrescriptionRepository;
import com.careflow.util.Result;

import java.util.ArrayList;
import java.util.List;

/** Collects everything stored about one patient: appointments, visits, prescriptions and invoices. */
public final class PatientHistoryService {

    private final PatientRepository patients;
    private final AppointmentRepository appointments;
    private final ConsultationRepository consultations;
    private final PrescriptionRepository prescriptions;
    private final InvoiceRepository invoices;
    private final ViewAssembler views;

    public PatientHistoryService(PatientRepository patients, AppointmentRepository appointments,
                                 ConsultationRepository consultations, PrescriptionRepository prescriptions,
                                 InvoiceRepository invoices, ViewAssembler views) {
        this.patients = patients;
        this.appointments = appointments;
        this.consultations = consultations;
        this.prescriptions = prescriptions;
        this.invoices = invoices;
        this.views = views;
    }

    public Result<PatientHistory> historyOf(String patientId) {
        return patients.require(patientId, "patient").flatMap(patient -> {
            List<InvoiceView> invoiceViews = new ArrayList<>();
            invoices.findForPatient(patientId).forEach(i -> invoiceViews.add(views.invoice(i)));
            return Result.ok(new PatientHistory(patient,
                    views.appointments(appointments.findForPatient(patientId)),
                    consultations.findCompletedForPatient(patientId),
                    prescriptions.findForPatient(patientId),
                    invoiceViews));
        });
    }
}
