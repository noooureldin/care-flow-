package com.careflow.queue;

import com.careflow.model.QueueEntry;

import java.time.LocalDateTime;
import java.util.Comparator;

/** Urgent before high before normal; equal priorities are served in arrival order. */
public final class PriorityOrdering implements QueueOrdering {

    @Override
    public Comparator<QueueEntry> comparator(LocalDateTime now) {
        return Comparator.comparingInt((QueueEntry e) -> -e.priority().rank())
                .thenComparing(QueueEntry::queuedAt)
                .thenComparing(QueueEntry::id);
    }

    @Override
    public String description() {
        return "Priority first, then arrival";
    }
}
