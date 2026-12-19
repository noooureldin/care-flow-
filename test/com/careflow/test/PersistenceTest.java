package com.careflow.test;

import com.careflow.app.Application;
import com.careflow.app.Bootstrap;
import com.careflow.dto.PatientForm;
import com.careflow.model.Patient;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** Scenario 2: unexpected failures leave no half-written data, and saved data survives a restart. */
public class PersistenceTest {

    private final Fixture f = new Fixture().signIn("reception");

    private PatientForm newPatient(String name, String address) {
        return new PatientForm(name, "01255566677", address, LocalDate.of(1990, 5, 5), "Hoda Salem", "01144433322", "");
    }

    private int patientCount() {
        return f.hospital.searchPatients("", true).get().size();
    }

    @Test
    public void dataSurvivesARestart() {
        Patient saved = Check.ok(f.hospital.registerPatient(newPatient("Dina Farag", "7 Park Road")));
        Application second = Bootstrap.build(f.storage, f.clock);
        Check.ok(second.hospital().login("reception", "careflow1"));
        boolean found = second.hospital().searchPatients("Dina", true).get().stream().anyMatch(p -> p.id().equals(saved.id()));
        Check.that(found, "the patient registered before the restart must still exist");
    }

    @Test
    public void diskFailureRollsTheWholeOperationBack() {
        int before = patientCount();
        f.storage.failWrites = true;
        var result = f.hospital.registerPatient(newPatient("Dina Farag", "7 Park Road"));
        Check.that(result.isFailure(), "the operation must fail when the disk fails");
        Check.that(!result.errors().isEmpty(), "the user must get a message");
        f.storage.failWrites = false;
        Check.equal(before, patientCount());
    }

    @Test
    public void afterAFailureTheNextOperationReusesTheSameId() {
        f.storage.failWrites = true;
        f.hospital.registerPatient(newPatient("Dina Farag", "7 Park Road"));
        f.storage.failWrites = false;
        Patient saved = Check.ok(f.hospital.registerPatient(newPatient("Dina Farag", "7 Park Road")));
        Check.equal("P-1013", saved.id());
    }

    @Test
    public void failedMultiTableOperationChangesNothing() {
        var appointment = f.hospital.appointments(f.today(), f.today(), null).get().get(0);
        f.signIn("reception");
        int waitingBefore = f.hospital.queue(null).get().entries().size();
        f.storage.failWrites = true;
        Check.that(f.hospital.checkIn(appointment.appointment().id(), null).isFailure(), "check-in must fail");
        f.storage.failWrites = false;
        Check.equal(waitingBefore, f.hospital.queue(null).get().entries().size());
        Check.equal(com.careflow.model.AppointmentStatus.BOOKED, f.hospital.appointments(f.today(), f.today(), null).get().stream()
                .filter(v -> v.appointment().id().equals(appointment.appointment().id())).findFirst().orElseThrow().appointment().status());
    }

    @Test
    public void validationFailureIsAResultNotAnException() {
        var result = f.hospital.registerPatient(newPatient("", ""));
        Check.that(result.isFailure(), "invalid input is rejected");
    }

    @Test
    public void specialCharactersSurviveTheCsvFormat() {
        String awkward = "Flat 4, \"Nile\" Tower, floor 3; code \\ 7";
        Patient saved = Check.ok(f.hospital.registerPatient(newPatient("Dina Farag", awkward)));
        Application second = Bootstrap.build(f.storage, f.clock);
        Check.ok(second.hospital().login("reception", "careflow1"));
        Patient loaded = second.hospital().searchPatients(saved.id(), true).get().get(0);
        Check.equal(awkward, loaded.address());
    }

    @Test
    public void damagedRowsAreSkippedWithAWarning() {
        var tables = f.storage.snapshot();
        String patientsTable = tables.keySet().stream().filter(k -> k.toLowerCase().contains("patient")).findFirst().orElseThrow();
        List<String> rows = new ArrayList<>(tables.get(patientsTable));
        rows.add("this,is,not,a,valid,patient,row");
        f.storage.put(patientsTable, rows);
        Application second = Bootstrap.build(f.storage, f.clock);
        Check.that(!second.loadWarnings().isEmpty(), "a warning must be reported");
        Check.ok(second.hospital().login("reception", "careflow1"));
        Check.equal(12, second.hospital().searchPatients("", true).get().size());
    }

    private String table(String part) {
        return f.storage.snapshot().keySet().stream().filter(k -> k.toLowerCase().contains(part)).findFirst().orElseThrow();
    }

    @Test
    public void rowsPointingAtMissingRecordsAreDroppedNotLeftToCrashLater() {
        String appointments = table("appointment");
        List<String> rows = new ArrayList<>(f.storage.snapshot().get(appointments));
        String copy = rows.get(1).replaceFirst("^[^,]+", "A-9999").replaceFirst(",P-\\d+,", ",P-0000,");
        rows.add(copy);
        f.storage.put(appointments, rows);
        Application second = Bootstrap.build(f.storage, f.clock);
        Check.that(second.loadWarnings().stream().anyMatch(w -> w.contains("refer to a record that does not exist")),
                "the orphan row must be reported");
        Check.ok(second.hospital().login("reception", "careflow1"));
        Check.ok(second.hospital().appointments(f.today().minusYears(1), f.today().plusYears(1), null));
    }

    @Test
    public void aRepeatedIdKeepsTheFirstRowAndWarns() {
        String patients = table("patient");
        List<String> rows = new ArrayList<>(f.storage.snapshot().get(patients));
        rows.add(rows.get(1));
        f.storage.put(patients, rows);
        Application second = Bootstrap.build(f.storage, f.clock);
        Check.that(second.loadWarnings().stream().anyMatch(w -> w.contains("appears twice")), "duplicate must be reported");
        Check.ok(second.hospital().login("reception", "careflow1"));
        Check.equal(12, second.hospital().searchPatients("", true).get().size());
    }

    @Test
    public void anUnreadableFileFallsBackToItsPreviousVersion() throws Exception {
        java.nio.file.Path dir = java.nio.file.Files.createTempDirectory("careflow-bad");
        Application first = Bootstrap.build(new com.careflow.repository.FileStorageBackend(dir), f.clock);
        first.hospital().login("reception", "careflow1");
        first.hospital().registerPatient(newPatient("Hoda Salem", "Smouha"));
        first.hospital().registerPatient(newPatient("Nadia Samy", "Gleem"));
        java.nio.file.Path file = dir.resolve("patients.csv");
        java.nio.file.Files.write(file, new byte[]{(byte) 0xC3, (byte) 0x28, (byte) 0xFF});
        Application second = Bootstrap.build(new com.careflow.repository.FileStorageBackend(dir), f.clock);
        Check.that(second.loadWarnings().stream().anyMatch(w -> w.contains("previous version was loaded")),
                "the fallback must be reported");
        second.hospital().login("reception", "careflow1");
        Check.that(second.hospital().searchPatients("", true).get().size() >= 12, "the backup rows must be back");
    }

    @Test
    public void aSecondProgramOnTheSameFolderIsRefused() throws Exception {
        java.nio.file.Path dir = java.nio.file.Files.createTempDirectory("careflow-lock");
        com.careflow.repository.FileStorageBackend.exclusiveOn(dir);
        Check.throwsException(com.careflow.exception.PersistenceException.class,
                () -> com.careflow.repository.FileStorageBackend.exclusiveOn(dir));
    }
}
