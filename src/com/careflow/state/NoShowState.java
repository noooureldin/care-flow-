package com.careflow.state;

import com.careflow.model.AppointmentStatus;

/** Terminal state: the patient did not attend. */
final class NoShowState extends AbstractAppointmentState {

    @Override
    public AppointmentStatus status() {
        return AppointmentStatus.NO_SHOW;
    }
}
