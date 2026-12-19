package com.careflow.test;

import com.careflow.app.Application;
import com.careflow.app.Bootstrap;
import com.careflow.dto.*;
import com.careflow.facade.HospitalOperations;
import com.careflow.model.*;
import com.careflow.util.Messages;
import com.careflow.util.Result;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

/** Ten people use the same hospital at the same moment; afterwards the data must still make sense. */
public class StressTest {

    private static final String INTERNAL_FAILURE = Messages.get("data-store.the-operation-failed-and-was", "").split("\\(")[0];

    /** One user's random working day. Every call may be refused; none may blow up or leave bad data. */
    static final class Worker implements Callable<Void> {
        private final Application app;
        private final String username;
        private final long seed;
        private final int steps;
        private final CountDownLatch gate;
        private final List<String> internal;
        private final AtomicInteger calls;
        private HospitalOperations h;
        private Random rnd;
        private LocalDate today;

        Worker(Application app, String username, long seed, int steps, CountDownLatch gate, LocalDate today,
               List<String> internal, AtomicInteger calls) {
            this.app = app; this.username = username; this.seed = seed; this.steps = steps; this.gate = gate;
            this.today = today; this.internal = internal; this.calls = calls;
        }

        @Override
        public Void call() throws Exception {
            h = app.newSession();
            rnd = new Random(seed);
            Check.ok(h.login(username, "careflow1"));
            gate.await();
            for (int i = 0; i < steps; i++) {
                step();
            }
            return null;
        }

        private <T> T seen(Result<T> r) {
            calls.incrementAndGet();
            if (r.isFailure() && String.join(" ", r.errors()).startsWith(INTERNAL_FAILURE.trim())) {
                internal.add(username + ": " + r.errors());
            }
            return r.isOk() ? r.get() : null;
        }

        private <T> T pick(List<T> list) {
            return list == null || list.isEmpty() ? null : list.get(rnd.nextInt(list.size()));
        }

        private String text(String base) {
            return base + " " + rnd.nextInt(1000);
        }

        private void step() {
            Role role = h.currentUser().orElseThrow().role();
            int n = rnd.nextInt(100);
            switch (role) {
                case RECEPTIONIST -> reception(n);
                case DOCTOR -> doctor(n);
                case PHARMACIST -> pharmacist(n);
                case ACCOUNTANT -> accountant(n);
                default -> admin(n);
            }
        }

        private PatientForm patientForm() {
            String phone = rnd.nextInt(5) == 0 ? "12" : "01" + (100000000 + rnd.nextInt(899999999));
            String name = rnd.nextInt(6) == 0 ? "" : text("Patient");
            return new PatientForm(name, phone, text("Street"), LocalDate.of(1930 + rnd.nextInt(90), 1 + rnd.nextInt(12), 1 + rnd.nextInt(28)),
                    text("Contact"), "01155555555", "");
        }

        private void reception(int n) {
            List<Patient> patients = seen(h.searchPatients("", true));
            if (n < 15) {
                seen(h.registerPatient(patientForm()));
            } else if (n < 22) {
                Patient p = pick(patients);
                if (p != null) seen(h.updatePatient(p.id(), patientForm()));
            } else if (n < 26) {
                Patient p = pick(patients);
                if (p != null) seen(h.setPatientActive(p.id(), rnd.nextBoolean()));
            } else if (n < 55) {
                List<Doctor> doctors = seen(h.doctors(null, true));
                Doctor d = pick(doctors);
                Patient p = pick(patients);
                if (d == null || p == null) return;
                LocalDate date = today.plusDays(rnd.nextInt(10) - 1);
                List<SlotView> slots = seen(h.slots(d.id(), date));
                SlotView s = slots == null ? null : pick(slots.stream().filter(x -> rnd.nextInt(8) == 0 || x.bookable()).toList());
                LocalTime time = s != null ? s.start() : LocalTime.of(rnd.nextInt(24), rnd.nextInt(60));
                seen(h.book(new AppointmentRequest(p.id(), d.id(), date, time, text("Reason"))));
            } else {
                List<AppointmentView> list = seen(h.appointments(today.minusDays(2), today.plusDays(10), null));
                AppointmentView v = pick(list);
                if (v == null) return;
                String id = v.appointment().id();
                if (n < 70) seen(h.checkIn(id, rnd.nextBoolean() ? null : Priority.values()[rnd.nextInt(3)]));
                else if (n < 78) seen(h.reschedule(id, today.plusDays(rnd.nextInt(8)), LocalTime.of(9 + rnd.nextInt(8), 15 * rnd.nextInt(4))));
                else if (n < 85) seen(h.cancelAppointment(id));
                else if (n < 90) seen(h.markNoShow(id));
                else {
                    QueueSnapshot q = seen(h.queue(null));
                    QueueView qv = q == null ? null : pick(q.entries());
                    if (qv != null) {
                        if (rnd.nextBoolean()) seen(h.changePriority(qv.entry().id(), Priority.values()[rnd.nextInt(3)]));
                        else seen(h.reportNoResponse(qv.entry().id()));
                    }
                }
            }
        }

        private void doctor(int n) {
            String me = h.currentUser().orElseThrow().doctorId();
            if (n < 20) {
                seen(h.callNext(me));
            } else if (n < 32) {
                QueueSnapshot q = seen(h.queue(me));
                QueueView called = q == null ? null : pick(q.entries().stream().filter(e -> e.entry().status() == QueueStatus.CALLED).toList());
                if (called != null) seen(h.startConsultation(called.entry().id()));
            } else if (n < 36) {
                QueueSnapshot q = seen(h.queue(null));
                QueueView other = q == null ? null : pick(q.entries());
                if (other != null) seen(h.startConsultation(other.entry().id()));
            } else {
                Optional<ConsultationWorkspace> ws = seen(h.openConsultation(me));
                if (ws == null || ws.isEmpty()) return;
                String id = ws.get().consultation().id();
                if (n < 55) {
                    seen(h.saveConsultation(id, new ConsultationForm(text("cough"),
                            new VitalsInput("120/80", "" + (50 + rnd.nextInt(100)), "37.2", "" + (80 + rnd.nextInt(25))),
                            rnd.nextInt(5) == 0 ? "" : text("diagnosis"), "")));
                } else if (n < 65) {
                    seen(h.requestTest(id, new TestForm(text("Blood test"), BigDecimal.valueOf(rnd.nextInt(300) - 20))));
                } else if (n < 85) {
                    List<Medication> meds = seen(h.medications(""));
                    List<PrescriptionLine> lines = new ArrayList<>();
                    for (int i = 0; i < 1 + rnd.nextInt(3); i++) {
                        Medication m = pick(meds);
                        if (m != null) lines.add(new PrescriptionLine(m.id(), "1 tablet", 1 + rnd.nextInt(3), 1 + rnd.nextInt(10), "", 1 + rnd.nextInt(30)));
                    }
                    seen(h.prescribe(id, lines));
                } else {
                    seen(h.completeConsultation(id));
                }
            }
        }

        private void pharmacist(int n) {
            if (n < 55) {
                List<PrescriptionView> pending = seen(h.pendingPrescriptions());
                PrescriptionView v = pick(pending);
                if (v == null) return;
                Map<String, Integer> q = new HashMap<>();
                for (PrescriptionItem item : v.prescription().items()) {
                    q.put(item.medicationId(), rnd.nextInt(item.quantity() + 3));
                }
                seen(h.dispense(v.prescription().id(), q));
            } else if (n < 65) {
                PrescriptionView v = pick(seen(h.pendingPrescriptions()));
                if (v != null) seen(h.rejectPrescription(v.prescription().id(), rnd.nextBoolean() ? "" : "Not suitable"));
            } else if (n < 85) {
                Medication m = pick(seen(h.medications("")));
                if (m != null) seen(h.addStock(m.id(), rnd.nextInt(60) - 5));
            } else {
                seen(h.addMedication(new MedicationForm(text("Drug"), "Tablet", rnd.nextInt(100), rnd.nextInt(20), BigDecimal.valueOf(rnd.nextInt(90) + 1))));
            }
        }

        private void accountant(int n) {
            List<InvoiceView> all = seen(h.invoices(null, ""));
            InvoiceView v = pick(all);
            if (v == null) return;
            String id = v.invoice().id();
            if (n < 55) {
                seen(h.recordPayment(id, BigDecimal.valueOf(rnd.nextInt(400) - 20), PaymentMethod.values()[rnd.nextInt(3)]));
            } else if (n < 75) {
                seen(h.applyDiscount(id, new DiscountForm(rnd.nextBoolean() ? DiscountType.PERCENTAGE : DiscountType.FIXED,
                        BigDecimal.valueOf(rnd.nextInt(120) - 5), "promo")));
            } else {
                seen(h.addServiceCharge(id, new ServiceChargeForm(text("Service"), 1 + rnd.nextInt(3), BigDecimal.valueOf(rnd.nextInt(200) - 10))));
            }
        }

        private void admin(int n) {
            if (n < 30) {
                seen(h.dashboard());
                seen(h.report(today.minusDays(30), today.plusDays(30)));
            } else if (n < 55) {
                Doctor d = pick(seen(h.doctors(null, true)));
                if (d != null) seen(h.setDoctorActive(d.id(), rnd.nextInt(4) != 0));
            } else if (n < 75) {
                seen(h.updateSettings(Map.of("queue.maxMissedCalls", "" + (1 + rnd.nextInt(5)))));
            } else if (n < 90) {
                seen(h.createUser(new UserForm(text("user"), "Some Person", Role.values()[rnd.nextInt(5)], null, "careflow1")));
            } else {
                seen(h.addDepartment(new DepartmentForm(text("Dept"), "")));
            }
        }
    }

    private static final String[] TEAM = {"reception", "reception", "reception", "ahmed.hassan", "mona.khalil", "omar.farouk",
            "pharmacist", "accountant", "accountant", "admin"};

    private List<String> run(Fixture f, int users, int steps, long seed) throws Exception {
        return run(f.app, f, users, steps, seed);
    }

    private List<String> run(Application app, Fixture f, int users, int steps, long seed) throws Exception {
        List<String> internal = Collections.synchronizedList(new ArrayList<>());
        AtomicInteger calls = new AtomicInteger();
        CountDownLatch gate = new CountDownLatch(1);
        ExecutorService pool = Executors.newFixedThreadPool(users);
        List<Future<Void>> done = new ArrayList<>();
        for (int i = 0; i < users; i++) {
            done.add(pool.submit(new Worker(app, TEAM[i % TEAM.length], seed + i, steps, gate, f.today(), internal, calls)));
        }
        gate.countDown();
        List<String> crashes = new ArrayList<>();
        for (Future<Void> d : done) {
            try {
                d.get(180, TimeUnit.SECONDS);
            } catch (ExecutionException e) {
                crashes.add(String.valueOf(e.getCause()) + " @ " + e.getCause().getStackTrace()[0]);
            }
        }
        pool.shutdownNow();
        System.out.println("    (" + calls.get() + " calls, " + internal.size() + " internal failures, " + crashes.size() + " crashes)");
        List<String> problems = new ArrayList<>(crashes);
        problems.addAll(internal.stream().distinct().limit(5).toList());
        return problems;
    }

    /** What must hold no matter what the users did. */
    private void assertConsistent(Fixture f) {
        Application again = Bootstrap.build(f.storage, f.clock);
        Check.that(again.loadWarnings().isEmpty(), "saved data does not load cleanly: " + again.loadWarnings());
        for (HospitalOperations h : List.of(f.hospital, again.newSession())) {
            Check.ok(h.login("admin", "careflow1"));
            LocalDate from = f.today().minusYears(1), to = f.today().plusYears(1);
            List<Appointment> all = Check.ok(h.appointments(from, to, null)).stream().map(AppointmentView::appointment).toList();
            List<String> bad = new ArrayList<>();
            List<Appointment> live = all.stream().filter(a -> a.status().occupiesSlot()).toList();
            for (int i = 0; i < live.size(); i++) {
                for (int j = i + 1; j < live.size(); j++) {
                    Appointment a = live.get(i), b = live.get(j);
                    boolean sameDay = a.date().equals(b.date());
                    boolean overlap = a.startTime().isBefore(b.startTime().plusMinutes(b.durationMinutes()))
                            && b.startTime().isBefore(a.startTime().plusMinutes(a.durationMinutes()));
                    if (sameDay && overlap && a.doctorId().equals(b.doctorId())) bad.add("doctor double-booked " + a.id() + "/" + b.id());
                    if (sameDay && overlap && a.patientId().equals(b.patientId())) bad.add("patient double-booked " + a.id() + "/" + b.id());
                }
            }
            for (Medication m : Check.ok(h.medications(""))) {
                if (m.stock() < 0) bad.add("negative stock " + m.name());
            }
            for (InvoiceView v : Check.ok(h.invoices(null, ""))) {
                var t = v.totals();
                if (t.remaining().signum() < 0) bad.add("overpaid invoice " + v.invoice().id());
                if (t.paid().compareTo(t.total()) > 0) bad.add("paid more than total " + v.invoice().id());
                if (t.total().signum() < 0) bad.add("negative total " + v.invoice().id());
            }
            Map<String, Appointment> byId = new HashMap<>();
            all.forEach(a -> byId.put(a.id(), a));
            Set<String> tokens = new HashSet<>();
            Set<String> appointmentsInQueue = new HashSet<>();
            for (QueueView q : Check.ok(h.queue(null)).entries()) {
                QueueEntry e = q.entry();
                if (!tokens.add(e.queuedAt().toLocalDate() + e.token())) bad.add("token used twice " + e.token());
                Appointment a = byId.get(e.appointmentId());
                if (a == null) { bad.add("queue entry without appointment " + e.id()); continue; }
                boolean waiting = e.status() == QueueStatus.WAITING || e.status() == QueueStatus.CALLED;
                if (waiting && a.status() != AppointmentStatus.CHECKED_IN) bad.add("queued but appointment is " + a.status() + " " + e.id());
                if (waiting && !appointmentsInQueue.add(a.id())) bad.add("appointment queued twice " + a.id());
                if (e.status() == QueueStatus.IN_CONSULTATION && a.status() != AppointmentStatus.IN_PROGRESS) bad.add("in consultation but appointment " + a.status());
            }
            Check.that(bad.isEmpty(), "inconsistent data: " + bad.stream().limit(8).toList() + " (" + bad.size() + " problems)");
        }
    }

    @Test
    public void oneUserAloneIsClean() throws Exception {
        Fixture f = new Fixture();
        List<String> problems = run(f, 1, 600, 7);
        Check.that(problems.isEmpty(), "single user: " + problems);
        assertConsistent(f);
    }

    @Test
    public void tenUsersAtTheSameTime() throws Exception {
        Fixture f = new Fixture();
        List<String> problems = run(f, 10, 400, 99);
        Check.that(problems.isEmpty(), "ten users: " + problems);
        assertConsistent(f);
    }

    /** Fails a share of the writes, at random moments, like a disk that is full or unplugged. */
    static final class FlakyBackend implements com.careflow.repository.StorageBackend {
        private final Fixture.MemoryBackend inner;
        private final Random chance;
        private final double failure;
        final AtomicInteger refused = new AtomicInteger();

        FlakyBackend(Fixture.MemoryBackend inner, long seed, double failure) {
            this.inner = inner; this.chance = new Random(seed); this.failure = failure;
        }

        @Override
        public List<String> read(String table) throws java.io.IOException {
            return inner.read(table);
        }

        @Override
        public synchronized void writeAll(Map<String, List<String>> changed) throws java.io.IOException {
            if (chance.nextDouble() < failure) {
                refused.incrementAndGet();
                throw new java.io.IOException("simulated disk failure");
            }
            inner.writeAll(changed);
        }
    }

    private String picture(HospitalOperations h) {
        Check.ok(h.login("admin", "careflow1"));
        LocalDate today = LocalDate.of(2026, 12, 16);
        StringBuilder out = new StringBuilder();
        out.append(Check.ok(h.searchPatients("", true))).append('\n');
        out.append(Check.ok(h.appointments(today.minusYears(1), today.plusYears(1), null)).stream().map(AppointmentView::appointment).toList()).append('\n');
        out.append(Check.ok(h.queue(null)).entries().stream().map(QueueView::entry).toList()).append('\n');
        out.append(Check.ok(h.medications(""))).append('\n');
        out.append(Check.ok(h.invoices(null, "")).stream().map(v -> v.invoice() + "" + v.totals()).toList()).append('\n');
        out.append(Check.ok(h.pendingPrescriptions()).stream().map(v -> v.prescription()).toList()).append('\n');
        out.append(Check.ok(h.users())).append('\n');
        out.append(Check.ok(h.doctors(null, true))).append('\n');
        return out.toString();
    }

    @Test
    public void aDiskThatFailsRandomlyNeverLeavesMemoryAndFileApart() throws Exception {
        for (long seed : new long[]{1, 2, 3}) {
            Fixture f = new Fixture();
            FlakyBackend flaky = new FlakyBackend(f.storage, seed, 0.25);
            Application app = Bootstrap.build(flaky, f.clock);
            List<String> problems = run(app, f, 10, 150, seed * 1000);
            Check.that(problems.isEmpty(), "failing disk (seed " + seed + "): " + problems);
            Check.that(flaky.refused.get() > 20, "the disk should have failed many times");
            String live = picture(app.newSession());
            Application reloaded = Bootstrap.build(f.storage, f.clock);
            Check.that(reloaded.loadWarnings().isEmpty(), "reload warnings: " + reloaded.loadWarnings());
            Check.equal(live, picture(reloaded.newSession()));
        }
    }
}
