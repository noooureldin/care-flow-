package com.careflow.state;

import com.careflow.model.AppointmentStatus;
import com.careflow.util.Result;

final class CheckedInState extends AbstractAppointmentState {

    @Override
    public AppointmentStatus status() {
        return AppointmentStatus.CHECKED_IN;
    }

    @Override
    public Result<AppointmentStatus> startConsultation() {
        return moveTo(AppointmentStatus.IN_PROGRESS);
    }

    @Override
    public Result<AppointmentStatus> cancel() {
        return moveTo(AppointmentStatus.CANCELLED);
    }

    @Override
    public Result<AppointmentStatus> markNoShow() {
        return moveTo(AppointmentStatus.NO_SHOW);
    }
}
