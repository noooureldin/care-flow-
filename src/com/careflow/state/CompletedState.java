package com.careflow.state;

import com.careflow.util.Messages;
import com.careflow.model.AppointmentStatus;
import com.careflow.util.Result;

/** Terminal state: nothing can happen to a completed appointment any more. */
final class CompletedState extends AbstractAppointmentState {

    @Override
    public AppointmentStatus status() {
        return AppointmentStatus.COMPLETED;
    }

    @Override
    public Result<AppointmentStatus> cancel() {
        return Result.fail(Messages.get("completed-state.a-completed-appointment-cannot-be"));
    }
}
