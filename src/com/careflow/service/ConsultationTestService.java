package com.careflow.service;

import com.careflow.util.Messages;
import com.careflow.dto.TestForm;
import com.careflow.event.EventType;
import com.careflow.model.ActivityKind;
import com.careflow.model.Consultation;
import com.careflow.model.TestRequest;
import com.careflow.repository.ConsultationRepository;
import com.careflow.util.DisplayNames;
import com.careflow.util.Money;
import com.careflow.util.Result;
import com.careflow.validation.ValidationResult;
import com.careflow.validation.Validator;

/** Requests medical tests during a visit; they are billed when the visit is completed. */
public final class ConsultationTestService {

    private final ConsultationRepository consultations;
    private final Validator<TestForm> validator;
    private final ViewAssembler views;
    private final UnitOfWork work;
    private final ActivityLog log;

    public ConsultationTestService(ConsultationRepository consultations, Validator<TestForm> validator,
                                   ViewAssembler views, UnitOfWork work, ActivityLog log) {
        this.consultations = consultations;
        this.validator = validator;
        this.views = views;
        this.work = work;
        this.log = log;
    }

    public Result<Consultation> requestTest(String consultationId, TestForm form) {
        ValidationResult check = validator.validate(form);
        if (!check.isValid()) {
            return check.toFailure();
        }
        return work.run(() -> consultations.require(consultationId, "consultation").flatMap(consultation -> {
            if (consultation.isCompleted()) {
                return Result.fail(Messages.get("consultation-test-service.tests-can-only-be-requested"));
            }
            String name = DisplayNames.clean(form.name());
            if (consultation.tests().stream().anyMatch(t -> t.name().equalsIgnoreCase(name))) {
                return Result.fail(Messages.get("consultation-test-service.has-already-been-requested-for", name));
            }
            Consultation updated = consultation.withTest(new TestRequest(name, Money.scale(form.price())));
            consultations.save(updated);
            log.record(ActivityKind.CONSULTATION, "Test requested: " + name + " for " + views.patientName(consultation.patientId()));
            return Result.ok(updated);
        }), EventType.CONSULTATIONS);
    }
}
