package com.careflow.test;

import com.careflow.dto.AppointmentView;
import com.careflow.model.AppointmentStatus;
import com.careflow.model.Doctor;
import com.careflow.model.Priority;
import com.careflow.model.QueueEntry;
import com.careflow.model.QueueStatus;

import java.util.List;

/** Check-in, priority ordering and the no-response rule. */
public class QueueTest {

    private final Fixture f = new Fixture().signIn("reception");
    private final Doctor ahmed = f.doctorNamed("Ahmed");

    private List<AppointmentView> todays() {
        return f.hospital.appointments(f.today(), f.today(), ahmed.id()).get();
    }

    private AppointmentView appointmentOf(String patientId) {
        return todays().stream().filter(v -> v.appointment().patientId().equals(patientId)).findFirst().orElseThrow();
    }

    private void asAhmed() {
        f.signIn("ahmed.hassan");
    }

    @Test
    public void urgentPatientIsCalledBeforeEarlierNormalOne() {
        Check.ok(f.hospital.checkIn(appointmentOf("P-1001").appointment().id(), Priority.NORMAL));
        Check.ok(f.hospital.checkIn(appointmentOf("P-1002").appointment().id(), Priority.URGENT));
        asAhmed();
        QueueEntry called = Check.ok(f.hospital.callNext(ahmed.id()));
        Check.equal("P-1002", called.patientId());
    }

    @Test
    public void childrenGetHighPriorityAutomatically() {
        Check.ok(f.hospital.checkIn(appointmentOf("P-1001").appointment().id(), Priority.NORMAL));
        QueueEntry child = Check.ok(f.hospital.checkIn(appointmentOf("P-1003").appointment().id(), null));
        Check.equal(Priority.HIGH, child.priority());
    }

    @Test
    public void samePriorityIsServedInArrivalOrder() {
        Check.ok(f.hospital.checkIn(appointmentOf("P-1002").appointment().id(), Priority.NORMAL));
        f.clock.advanceMinutes(5);
        Check.ok(f.hospital.checkIn(appointmentOf("P-1001").appointment().id(), Priority.NORMAL));
        asAhmed();
        Check.equal("P-1002", Check.ok(f.hospital.callNext(ahmed.id())).patientId());
    }

    @Test
    public void patientCannotCheckInTwice() {
        String id = appointmentOf("P-1001").appointment().id();
        Check.ok(f.hospital.checkIn(id, null));
        Check.that(f.hospital.checkIn(id, null).isFailure(), "second check-in must be refused");
    }

    @Test
    public void onlyTodaysAppointmentsCanCheckIn() {
        var tomorrow = f.hospital.appointments(f.today().plusDays(1), f.today().plusDays(1), null).get().get(0);
        Check.that(f.hospital.checkIn(tomorrow.appointment().id(), null).isFailure(), "tomorrow's appointment");
    }

    @Test
    public void cancelledAppointmentCannotCheckIn() {
        String id = appointmentOf("P-1001").appointment().id();
        Check.ok(f.hospital.cancelAppointment(id));
        Check.that(f.hospital.checkIn(id, null).isFailure(), "cancelled appointment");
    }

    @Test
    public void callingWithAnEmptyQueueIsRefused() {
        asAhmed();
        Check.rejected(f.hospital.callNext(ahmed.id()), "no");
    }

    @Test
    public void doctorCannotCallAnotherPatientWhileOneIsCalled() {
        Check.ok(f.hospital.checkIn(appointmentOf("P-1001").appointment().id(), null));
        Check.ok(f.hospital.checkIn(appointmentOf("P-1002").appointment().id(), null));
        asAhmed();
        Check.ok(f.hospital.callNext(ahmed.id()));
        Check.that(f.hospital.callNext(ahmed.id()).isFailure(), "a patient is already called");
    }

    @Test
    public void firstNoResponseRequeuesAndSecondMarksNoShow() {
        String appointmentId = appointmentOf("P-1001").appointment().id();
        Check.ok(f.hospital.checkIn(appointmentId, Priority.NORMAL));
        asAhmed();
        QueueEntry first = Check.ok(f.hospital.callNext(ahmed.id()));
        QueueEntry afterFirst = Check.ok(f.hospital.reportNoResponse(first.id()));
        Check.equal(QueueStatus.WAITING, afterFirst.status());
        Check.equal(1, afterFirst.missedCalls());

        Check.ok(f.hospital.callNext(ahmed.id()));
        QueueEntry afterSecond = Check.ok(f.hospital.reportNoResponse(first.id()));
        Check.equal(QueueStatus.MISSED, afterSecond.status());
        Check.equal(AppointmentStatus.NO_SHOW, todays().stream()
                .filter(v -> v.appointment().id().equals(appointmentId)).findFirst().orElseThrow().appointment().status());
    }

    @Test
    public void noResponseOnAWaitingEntryIsRefused() {
        QueueEntry entry = Check.ok(f.hospital.checkIn(appointmentOf("P-1001").appointment().id(), null));
        asAhmed();
        Check.that(f.hospital.reportNoResponse(entry.id()).isFailure(), "the patient was never called");
    }

    @Test
    public void priorityCanBeRaisedWhileWaiting() {
        QueueEntry entry = Check.ok(f.hospital.checkIn(appointmentOf("P-1001").appointment().id(), Priority.NORMAL));
        Check.equal(Priority.URGENT, Check.ok(f.hospital.changePriority(entry.id(), Priority.URGENT)).priority());
    }
}
