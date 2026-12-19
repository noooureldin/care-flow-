package com.careflow.test;

import com.careflow.app.Application;
import com.careflow.app.Bootstrap;
import com.careflow.facade.HospitalOperations;
import com.careflow.model.Doctor;
import com.careflow.repository.StorageBackend;

import java.io.IOException;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** A complete CareFlow system on in-memory storage with a clock the test controls. */
public final class Fixture {

    /** Wednesday 16 December 2026, 10:00. */
    public static final Instant START = Instant.parse("2026-12-16T10:00:00Z");

    public final MutableClock clock = new MutableClock(START);
    public final MemoryBackend storage = new MemoryBackend();
    public final Application app;
    public final HospitalOperations hospital;

    public Fixture() {
        this.app = Bootstrap.build(storage, clock);
        this.hospital = app.hospital();
    }

    public Fixture signIn(String username) {
        hospital.logout();
        Check.ok(hospital.login(username, "careflow1"));
        return this;
    }

    public LocalDate today() {
        return LocalDate.now(clock);
    }

    public Doctor doctorNamed(String nameFragment) {
        return hospital.doctors(null, true).get().stream()
                .filter(d -> d.fullName().contains(nameFragment)).findFirst().orElseThrow();
    }

    /** A clock whose time can be moved forward. */
    public static final class MutableClock extends Clock {
        private Instant now;

        MutableClock(Instant start) {
            this.now = start;
        }

        public void advanceMinutes(long minutes) {
            now = now.plusSeconds(minutes * 60);
        }

        @Override
        public ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return this;
        }

        @Override
        public Instant instant() {
            return now;
        }
    }

    /** Storage that lives in memory and can be told to fail, to simulate a disk error. */
    public static final class MemoryBackend implements StorageBackend {
        private final Map<String, List<String>> tables = new HashMap<>();
        public boolean failWrites;
        public int writes;

        @Override
        public List<String> read(String tableName) {
            return List.copyOf(tables.getOrDefault(tableName, List.of()));
        }

        @Override
        public void writeAll(Map<String, List<String>> changed) throws IOException {
            if (failWrites) {
                throw new IOException("simulated disk failure");
            }
            writes++;
            changed.forEach((name, rows) -> tables.put(name, List.copyOf(rows)));
        }

        public Map<String, List<String>> snapshot() {
            return new LinkedHashMap<>(tables);
        }

        public void put(String table, List<String> rows) {
            tables.put(table, rows);
        }
    }
}
