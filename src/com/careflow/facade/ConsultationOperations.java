package com.careflow.facade;

import com.careflow.dto.ConsultationForm;
import com.careflow.dto.ConsultationWorkspace;
import com.careflow.dto.PrescriptionLine;
import com.careflow.dto.TestForm;
import com.careflow.model.Consultation;
import com.careflow.model.Prescription;
import com.careflow.security.Permission;
import com.careflow.security.Requires;
import com.careflow.util.Result;
import java.util.List;
import java.util.Optional;

/** The doctor's consultation workflow. */
public interface ConsultationOperations {

    @Requires(Permission.CONSULTATION_VIEW)
    Result<Optional<ConsultationWorkspace>> openConsultation(String doctorId);

    @Requires(Permission.CONSULTATION_PERFORM)
    Result<Consultation> startConsultation(String queueEntryId);

    @Requires(Permission.CONSULTATION_PERFORM)
    Result<Consultation> saveConsultation(String consultationId, ConsultationForm form);

    @Requires(Permission.CONSULTATION_PERFORM)
    Result<Consultation> requestTest(String consultationId, TestForm form);

    @Requires(Permission.CONSULTATION_PERFORM)
    Result<Prescription> prescribe(String consultationId, List<PrescriptionLine> lines);

    @Requires(Permission.CONSULTATION_PERFORM)
    Result<Consultation> completeConsultation(String consultationId);
}
