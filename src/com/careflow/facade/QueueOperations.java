package com.careflow.facade;

import com.careflow.dto.QueueSnapshot;
import com.careflow.model.Priority;
import com.careflow.model.QueueEntry;
import com.careflow.security.Permission;
import com.careflow.security.Requires;
import com.careflow.util.Result;

/** Check-in and the waiting room. */
public interface QueueOperations {

    @Requires(Permission.QUEUE_VIEW)
    Result<QueueSnapshot> queue(String doctorId);

    @Requires(Permission.QUEUE_MANAGE)
    Result<QueueEntry> checkIn(String appointmentId, Priority priority);

    @Requires(Permission.QUEUE_MANAGE)
    Result<QueueEntry> changePriority(String queueEntryId, Priority priority);

    @Requires(Permission.QUEUE_CALL)
    Result<QueueEntry> callNext(String doctorId);

    @Requires(Permission.QUEUE_CALL)
    Result<QueueEntry> reportNoResponse(String queueEntryId);
}
