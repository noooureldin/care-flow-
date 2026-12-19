package com.careflow.service;

import com.careflow.dto.ConsultationWorkspace;
import com.careflow.model.Consultation;
import com.careflow.model.Patient;
import com.careflow.model.Prescription;
import com.careflow.repository.ConsultationRepository;
import com.careflow.repository.PatientRepository;
import com.careflow.repository.PrescriptionRepository;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/** Assembles what the consultation screen shows: the patient, the open visit, earlier visits and the prescription. */
public final class ConsultationQueryService {

    private final ConsultationRepository consultations;
    private final PatientRepository patients;
    private final PrescriptionRepository prescriptions;
    private final ViewAssembler views;
    private final Clock clock;

    public ConsultationQueryService(ConsultationRepository consultations, PatientRepository patients,
                                    PrescriptionRepository prescriptions, ViewAssembler views, Clock clock) {
        this.consultations = consultations;
        this.patients = patients;
        this.prescriptions = prescriptions;
        this.views = views;
        this.clock = clock;
    }

    /** The doctor a consultation belongs to, used for ownership checks. */
    public Optional<String> doctorOf(String consultationId) {
        return consultations.findById(consultationId).map(Consultation::doctorId);
    }

    /** The visit a doctor is currently conducting, if any. */
    public Optional<ConsultationWorkspace> openFor(String doctorId) {
        return consultations.findOpenForDoctor(doctorId).map(this::workspaceOf);
    }

    public Optional<ConsultationWorkspace> find(String consultationId) {
        return consultations.findById(consultationId).map(this::workspaceOf);
    }

    private ConsultationWorkspace workspaceOf(Consultation consultation) {
        Patient patient = patients.findById(consultation.patientId()).orElseThrow();
        List<Consultation> previous = consultations.findCompletedForPatient(patient.id());
        previous.removeIf(c -> c.id().equals(consultation.id()));
        Prescription prescription = prescriptions.findByConsultation(consultation.id()).orElse(null);
        return new ConsultationWorkspace(consultation, patient, patient.ageOn(LocalDate.now(clock)),
                views.departmentName(consultation.doctorId()), previous, prescription);
    }
}
