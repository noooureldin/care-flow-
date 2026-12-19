package com.careflow.facade;

import com.careflow.dto.QueueSnapshot;
import com.careflow.model.Priority;
import com.careflow.model.QueueEntry;
import com.careflow.service.CheckInService;
import com.careflow.service.QueueCallService;
import com.careflow.service.QueueQueryService;
import com.careflow.util.Result;

/** The queue operations: hands each request to the service that owns it. */
final class QueueFacade implements QueueOperations {

    private final CheckInService checkIn;
    private final QueueCallService queueCall;
    private final QueueQueryService queueQuery;
    private final DoctorScopeGuard scope;

    QueueFacade(CheckInService checkIn, QueueCallService queueCall, QueueQueryService queueQuery, DoctorScopeGuard scope) {
        this.checkIn = checkIn;
        this.queueCall = queueCall;
        this.queueQuery = queueQuery;
        this.scope = scope;
    }

    @Override
    public Result<QueueSnapshot> queue(String doctorId) {
        return Result.ok(queueQuery.snapshot(doctorId));
    }

    @Override
    public Result<QueueEntry> checkIn(String appointmentId, Priority priority) {
        return checkIn.checkIn(appointmentId, priority);
    }

    @Override
    public Result<QueueEntry> changePriority(String queueEntryId, Priority priority) {
        return queueCall.changePriority(queueEntryId, priority);
    }

    @Override
    public Result<QueueEntry> callNext(String doctorId) {
        return scope.guard(doctorId, () -> queueCall.callNext(doctorId));
    }

    @Override
    public Result<QueueEntry> reportNoResponse(String queueEntryId) {
        return scope.guardOwner(queueQuery.doctorOf(queueEntryId), () -> queueCall.reportNoResponse(queueEntryId));
    }
}
