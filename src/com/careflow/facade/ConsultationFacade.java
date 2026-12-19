package com.careflow.facade;

import com.careflow.dto.ConsultationForm;
import com.careflow.dto.ConsultationWorkspace;
import com.careflow.dto.PrescriptionLine;
import com.careflow.dto.TestForm;
import com.careflow.model.Consultation;
import com.careflow.model.Prescription;
import com.careflow.service.ConsultationQueryService;
import com.careflow.service.ConsultationService;
import com.careflow.service.ConsultationTestService;
import com.careflow.service.PrescribingService;
import com.careflow.service.QueueQueryService;
import com.careflow.util.Result;
import java.util.List;
import java.util.Optional;

/** The consultation operations: hands each request to the service that owns it. */
final class ConsultationFacade implements ConsultationOperations {

    private final ConsultationService consultation;
    private final ConsultationQueryService consultationQuery;
    private final PrescribingService prescribing;
    private final QueueQueryService queueQuery;
    private final ConsultationTestService tests;
    private final DoctorScopeGuard scope;

    ConsultationFacade(ConsultationService consultation, ConsultationQueryService consultationQuery, PrescribingService prescribing, QueueQueryService queueQuery, ConsultationTestService tests, DoctorScopeGuard scope) {
        this.consultation = consultation;
        this.consultationQuery = consultationQuery;
        this.prescribing = prescribing;
        this.queueQuery = queueQuery;
        this.tests = tests;
        this.scope = scope;
    }

    @Override
    public Result<Optional<ConsultationWorkspace>> openConsultation(String doctorId) {
        return scope.guard(doctorId, () -> Result.ok(consultationQuery.openFor(doctorId)));
    }

    @Override
    public Result<Consultation> startConsultation(String queueEntryId) {
        return scope.guardOwner(queueQuery.doctorOf(queueEntryId), () -> consultation.start(queueEntryId));
    }

    @Override
    public Result<Consultation> saveConsultation(String consultationId, ConsultationForm form) {
        return scope.guardOwner(consultationQuery.doctorOf(consultationId), () -> consultation.saveRecord(consultationId, form));
    }

    @Override
    public Result<Consultation> requestTest(String consultationId, TestForm form) {
        return scope.guardOwner(consultationQuery.doctorOf(consultationId), () -> tests.requestTest(consultationId, form));
    }

    @Override
    public Result<Prescription> prescribe(String consultationId, List<PrescriptionLine> lines) {
        return scope.guardOwner(consultationQuery.doctorOf(consultationId), () -> prescribing.prescribe(consultationId, lines));
    }

    @Override
    public Result<Consultation> completeConsultation(String consultationId) {
        return scope.guardOwner(consultationQuery.doctorOf(consultationId), () -> consultation.complete(consultationId));
    }
}
