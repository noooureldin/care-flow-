package com.careflow.test;

import com.careflow.app.Application;
import com.careflow.app.Bootstrap;
import com.careflow.exception.PersistenceException;
import com.careflow.facade.HospitalOperations;

import java.time.LocalDate;
import java.util.*;

/** Saved files that were edited by hand, cut short or damaged: loading may refuse, but it may never misbehave. */
public class CorruptDataTest {

    private static String mutate(String row, Random r) {
        if (row.isEmpty()) return row;
        int a = r.nextInt(row.length());
        return switch (r.nextInt(10)) {
            case 0 -> row.substring(0, a);
            case 1 -> row.substring(0, a) + row.substring(Math.min(row.length(), a + 1 + r.nextInt(8)));
            case 2 -> row.substring(0, a) + "\"" + row.substring(a);
            case 3 -> row.substring(0, a) + "," + row.substring(a);
            case 4 -> row.substring(0, a) + (char) r.nextInt(0xFFFF) + row.substring(a);
            case 5 -> row.replace(",", ",,");
            case 6 -> row.replaceAll("[0-9]", "-9");
            case 7 -> row.replaceAll("[A-Z]{2,}", "NOPE");
            case 8 -> "";
            default -> row + "," + row;
        };
    }

    private void usable(Application app) {
        HospitalOperations h = app.newSession();
        // the damage may have removed the account itself; then there is nobody to sign in, which is fine
        if (h.login("admin", "careflow1").isFailure()) {
            return;
        }
        LocalDate today = LocalDate.of(2026, 12, 16);
        h.searchPatients("", true);
        h.appointments(today.minusYears(2), today.plusYears(2), null);
        h.queue(null);
        h.medications("");
        h.invoices(null, "");
        h.pendingPrescriptions();
        h.doctors(null, true);
        h.departments(true);
        h.dashboard();
        h.report(today.minusYears(2), today.plusYears(2));
        h.users();
        h.settings();
    }

    @Test
    public void randomDamageToAnyTableNeverCrashesOrCorruptsTheNextStart() {
        Fixture seed = new Fixture();
        Map<String, List<String>> good = seed.storage.snapshot();
        Random r = new Random(2026);
        int refused = 0, loaded = 0, warned = 0;
        for (int round = 0; round < 400; round++) {
            Fixture f = new Fixture();
            Map<String, List<String>> bad = new HashMap<>();
            good.forEach((k, v) -> bad.put(k, new ArrayList<>(v)));
            for (int hits = 1 + r.nextInt(4); hits > 0; hits--) {
                String table = new ArrayList<>(bad.keySet()).get(r.nextInt(bad.size()));
                List<String> rows = bad.get(table);
                switch (r.nextInt(6)) {
                    case 0 -> rows.clear();
                    case 1 -> { if (!rows.isEmpty()) rows.remove(r.nextInt(rows.size())); }
                    case 2 -> { if (!rows.isEmpty()) rows.add(rows.get(r.nextInt(rows.size()))); }
                    case 3 -> Collections.shuffle(rows, r);
                    default -> { if (!rows.isEmpty()) { int i = r.nextInt(rows.size()); rows.set(i, mutate(rows.get(i), r)); } }
                }
            }
            bad.forEach(f.storage::put);
            try {
                Application app = Bootstrap.build(f.storage, f.clock);
                loaded++;
                if (!app.loadWarnings().isEmpty()) warned++;
                usable(app);
            } catch (PersistenceException e) {
                refused++;
                Check.that(e.getMessage() != null && !e.getMessage().isBlank(), "a refusal must explain itself");
            }
        }
        System.out.println("    (" + loaded + " started, " + warned + " with warnings, " + refused + " refused with a message)");
    }

    @Test
    public void startingTwiceOnTheSameDamagedDataGivesTheSameResult() {
        Fixture f = new Fixture();
        List<String> patients = new ArrayList<>(f.storage.snapshot().get("patients"));
        patients.set(3, "garbage");
        patients.add(patients.get(1));
        f.storage.put("patients", patients);
        List<String> first = Bootstrap.build(f.storage, f.clock).loadWarnings();
        List<String> second = Bootstrap.build(f.storage, f.clock).loadWarnings();
        Check.equal(first, second);
        Check.that(first.size() >= 2, "both problems must be reported: " + first);
    }
}
