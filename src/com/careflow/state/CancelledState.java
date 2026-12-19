package com.careflow.state;

import com.careflow.util.Messages;
import com.careflow.model.AppointmentStatus;
import com.careflow.util.Result;

/** Terminal state. */
final class CancelledState extends AbstractAppointmentState {

    @Override
    public AppointmentStatus status() {
        return AppointmentStatus.CANCELLED;
    }

    @Override
    public Result<AppointmentStatus> cancel() {
        return Result.fail(Messages.get("cancelled-state.this-appointment-is-already-cancelled"));
    }
}
