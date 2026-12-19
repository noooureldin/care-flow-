package com.careflow.service;

import com.careflow.model.ActivityEntry;
import com.careflow.model.ActivityKind;
import com.careflow.repository.ActivityRepository;

import java.time.Clock;
import java.time.LocalDateTime;

/**
 * Appends to the activity feed shown on the dashboard. Entries are written
 * inside the same unit of work as the change they describe, so the feed can
 * never mention something that was rolled back.
 */
public final class ActivityLog {

    private final ActivityRepository entries;
    private final Clock clock;

    public ActivityLog(ActivityRepository entries, Clock clock) {
        this.entries = entries;
        this.clock = clock;
    }

    public void record(ActivityKind kind, String message) {
        entries.save(new ActivityEntry(entries.nextId(), LocalDateTime.now(clock), kind, message));
        entries.trim();
    }
}
