package com.careflow.service;

import com.careflow.util.Messages;
import com.careflow.dto.PrescriptionLine;
import com.careflow.event.EventType;
import com.careflow.model.ActivityKind;
import com.careflow.model.Medication;
import com.careflow.model.Prescription;
import com.careflow.model.PrescriptionItem;
import com.careflow.model.PrescriptionStatus;
import com.careflow.repository.ConsultationRepository;
import com.careflow.repository.MedicationRepository;
import com.careflow.repository.PrescriptionRepository;
import com.careflow.util.DisplayNames;
import com.careflow.util.Result;
import com.careflow.validation.ValidationResult;
import com.careflow.validation.Validator;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/** Writes the prescription of an open consultation. Saving again replaces it, as long as nothing was dispensed. */
public final class PrescribingService {

    private final ConsultationRepository consultations;
    private final PrescriptionRepository prescriptions;
    private final MedicationRepository medications;
    private final Validator<PrescriptionLine> lineValidator;
    private final ViewAssembler views;
    private final UnitOfWork work;
    private final ActivityLog log;
    private final Clock clock;

    public PrescribingService(ConsultationRepository consultations, PrescriptionRepository prescriptions,
                              MedicationRepository medications, Validator<PrescriptionLine> lineValidator,
                              ViewAssembler views, UnitOfWork work, ActivityLog log, Clock clock) {
        this.consultations = consultations;
        this.prescriptions = prescriptions;
        this.medications = medications;
        this.lineValidator = lineValidator;
        this.views = views;
        this.work = work;
        this.log = log;
        this.clock = clock;
    }

    public Result<Prescription> prescribe(String consultationId, List<PrescriptionLine> lines) {
        if (lines == null || lines.isEmpty()) {
            return Result.fail(Messages.get("prescribing-service.add-at-least-one-medication"));
        }
        List<String> problems = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        for (int i = 0; i < lines.size(); i++) {
            ValidationResult check = lineValidator.validate(lines.get(i));
            for (String error : check.errors()) {
                problems.add(Messages.get("prescribing-service.line", (i + 1), error));
            }
            if (lines.get(i).medicationId() != null && !seen.add(lines.get(i).medicationId())) {
                problems.add(Messages.get("prescribing-service.line-the-same-medication-is", (i + 1)));
            }
        }
        if (!problems.isEmpty()) {
            return Result.fail(problems);
        }
        return work.run(() -> consultations.require(consultationId, "consultation").flatMap(consultation -> {
            if (consultation.isCompleted()) {
                return Result.fail(Messages.get("prescribing-service.a-prescription-can-only-be"));
            }
            Optional<Prescription> existing = prescriptions.findByConsultation(consultationId);
            if (existing.isPresent() && existing.get().anyDispensed()) {
                return Result.fail(Messages.get("prescribing-service.part-of-this-prescription-has"));
            }
            List<PrescriptionItem> items = new ArrayList<>();
            for (PrescriptionLine line : lines) {
                Medication medication = medications.findById(line.medicationId()).orElse(null);
                if (medication == null) {
                    return Result.fail(Messages.get("prescribing-service.a-selected-medication-is-not"));
                }
                items.add(new PrescriptionItem(medication.id(), medication.name(), DisplayNames.clean(line.dosage()),
                        line.timesPerDay(), line.durationDays(), DisplayNames.clean(line.instructions()),
                        line.quantity(), 0));
            }
            String id = existing.map(Prescription::id).orElseGet(prescriptions::nextId);
            Prescription prescription = new Prescription(id, consultationId, consultation.patientId(),
                    consultation.doctorId(), LocalDateTime.now(clock), PrescriptionStatus.PENDING, items, "");
            prescriptions.save(prescription);
            consultations.save(consultation.withPrescription(id));
            log.record(ActivityKind.CONSULTATION, "Prescription " + id + " written for " + views.patientName(consultation.patientId()));
            return Result.ok(prescription);
        }), EventType.CONSULTATIONS, EventType.PHARMACY);
    }
}
