package com.careflow.test;

import com.careflow.dto.AppointmentRequest;
import com.careflow.model.Appointment;
import com.careflow.model.AppointmentStatus;
import com.careflow.model.Doctor;
import com.careflow.util.Result;

import java.time.LocalDate;
import java.time.LocalTime;

/** Scenario 1: invalid booking operations are refused with a clear message and change nothing. */
public class BookingTest {

    private final Fixture f = new Fixture().signIn("reception");
    private final Doctor ahmed = f.doctorNamed("Ahmed");   // Monday to Friday, 09:00-17:00, 30 minute slots
    private final LocalDate thursday = f.today().plusDays(1);

    private Result<Appointment> book(String patient, Doctor doctor, LocalDate date, String time) {
        return f.hospital.book(new AppointmentRequest(patient, doctor.id(), date, LocalTime.parse(time), "Check-up"));
    }

    @Test
    public void validBookingIsAccepted() {
        Appointment a = Check.ok(book("P-1001", ahmed, thursday, "09:00"));
        Check.equal(AppointmentStatus.BOOKED, a.status());
    }

    @Test
    public void sameSlotCannotBeBookedTwice() {
        Check.ok(book("P-1001", ahmed, thursday, "09:00"));
        Check.rejected(book("P-1002", ahmed, thursday, "09:00"), "already booked");
    }

    @Test
    public void patientCannotBeInTwoPlacesAtOnce() {
        Doctor mona = f.doctorNamed("Mona");
        Check.ok(book("P-1001", ahmed, thursday, "09:00"));
        Check.rejected(book("P-1001", mona, thursday, "09:00"), "already has an appointment");
    }

    @Test
    public void doctorDoesNotWorkAtWeekends() {
        LocalDate saturday = f.today().plusDays(3);
        Check.rejected(book("P-1001", ahmed, saturday, "10:00"), "does not work");
    }

    @Test
    public void pastTimeIsRefused() {
        Check.rejected(book("P-1001", ahmed, f.today(), "09:00"), "already passed");
    }

    @Test
    public void timeMustBeOnTheSlotGrid() {
        Check.rejected(book("P-1001", ahmed, thursday, "09:10"), "start every");
    }

    @Test
    public void workingHoursBoundaries() {
        Check.ok(book("P-1001", ahmed, thursday, "09:00"));            // first slot
        Check.ok(book("P-1002", ahmed, thursday, "16:30"));            // last slot
        Check.that(book("P-1003", ahmed, thursday, "08:30").isFailure(), "before opening");
        Check.that(book("P-1003", ahmed, thursday, "17:00").isFailure(), "at closing time no slot remains");
    }

    @Test
    public void bookingHorizonIsEnforced() {
        LocalDate far = f.today().plusDays(400);
        while (far.getDayOfWeek().getValue() > 5) {
            far = far.plusDays(1);
        }
        Check.rejected(book("P-1001", ahmed, far, "10:00"), "days ahead");
    }

    @Test
    public void unknownPatientAndMissingFieldsAreRefused() {
        Check.rejected(book("P-9999", ahmed, thursday, "10:00"), "does not exist");
        Check.that(f.hospital.book(new AppointmentRequest(null, ahmed.id(), thursday, null, "")).isFailure(), "missing fields");
    }

    @Test
    public void inactivePatientCannotBook() {
        var patient = Check.ok(f.hospital.registerPatient(new com.careflow.dto.PatientForm("Dina Farag", "01255566677", "7 Park Road",
                LocalDate.of(1990, 5, 5), "Hoda Salem", "01144433322", "")));
        Check.ok(f.hospital.setPatientActive(patient.id(), false));
        Check.rejected(book(patient.id(), ahmed, thursday, "10:00"), "inactive");
    }

    @Test
    public void patientWithUpcomingAppointmentsCannotBeDeactivated() {
        Check.rejected(f.hospital.setPatientActive("P-1001", false), "upcoming appointments");
    }

    @Test
    public void cancelledSlotCanBeBookedAgain() {
        Appointment first = Check.ok(book("P-1001", ahmed, thursday, "09:00"));
        Check.ok(f.hospital.cancelAppointment(first.id()));
        Check.ok(book("P-1002", ahmed, thursday, "09:00"));
    }

    @Test
    public void cancelTwiceIsRefused() {
        Appointment first = Check.ok(book("P-1001", ahmed, thursday, "09:00"));
        Check.ok(f.hospital.cancelAppointment(first.id()));
        Check.rejected(f.hospital.cancelAppointment(first.id()), "already cancelled");
    }

    @Test
    public void rescheduleMovesTheAppointmentAndFreesTheOldSlot() {
        Appointment first = Check.ok(book("P-1001", ahmed, thursday, "09:00"));
        Appointment moved = Check.ok(f.hospital.reschedule(first.id(), thursday, LocalTime.of(10, 0)));
        Check.equal(LocalTime.of(10, 0), moved.startTime());
        Check.ok(book("P-1002", ahmed, thursday, "09:00"));
    }

    @Test
    public void rescheduleIntoATakenSlotIsRefused() {
        Appointment first = Check.ok(book("P-1001", ahmed, thursday, "09:00"));
        Check.ok(book("P-1002", ahmed, thursday, "10:00"));
        Check.rejected(f.hospital.reschedule(first.id(), thursday, LocalTime.of(10, 0)), "already booked");
    }
}
