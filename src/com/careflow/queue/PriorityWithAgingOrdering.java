package com.careflow.queue;

import com.careflow.model.Priority;
import com.careflow.model.QueueEntry;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Comparator;

/**
 * Priority first, but a patient who keeps waiting gains one priority level
 * for every {@code agingMinutes}, so a normal-priority patient is never
 * overtaken forever by a stream of urgent ones.
 */
public final class PriorityWithAgingOrdering implements QueueOrdering {

    private final int agingMinutes;

    public PriorityWithAgingOrdering(int agingMinutes) {
        if (agingMinutes <= 0) {
            throw new IllegalArgumentException("Aging interval must be positive");
        }
        this.agingMinutes = agingMinutes;
    }

    @Override
    public Comparator<QueueEntry> comparator(LocalDateTime now) {
        return Comparator.comparingInt((QueueEntry e) -> -effectiveRank(e, now))
                .thenComparing(QueueEntry::queuedAt)
                .thenComparing(QueueEntry::id);
    }

    int effectiveRank(QueueEntry entry, LocalDateTime now) {
        long waited = Math.max(0, Duration.between(entry.queuedAt(), now).toMinutes());
        long bonus = waited / agingMinutes;
        return (int) Math.min(Priority.URGENT.rank(), entry.priority().rank() + bonus);
    }

    @Override
    public String description() {
        return "Priority first, +1 level for every " + agingMinutes + " minutes of waiting";
    }
}
