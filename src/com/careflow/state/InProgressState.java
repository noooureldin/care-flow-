package com.careflow.state;

import com.careflow.util.Messages;
import com.careflow.model.AppointmentStatus;
import com.careflow.util.Result;

final class InProgressState extends AbstractAppointmentState {

    @Override
    public AppointmentStatus status() {
        return AppointmentStatus.IN_PROGRESS;
    }

    @Override
    public Result<AppointmentStatus> complete() {
        return moveTo(AppointmentStatus.COMPLETED);
    }

    @Override
    public Result<AppointmentStatus> cancel() {
        return Result.fail(Messages.get("in-progress-state.a-consultation-that-is-already"));
    }
}
