package com.careflow.queue;

import com.careflow.model.QueueEntry;

import java.time.LocalDateTime;
import java.util.Comparator;

/** First come, first served; priority is ignored. */
public final class ArrivalOrdering implements QueueOrdering {

    @Override
    public Comparator<QueueEntry> comparator(LocalDateTime now) {
        return Comparator.comparing(QueueEntry::queuedAt).thenComparing(QueueEntry::id);
    }

    @Override
    public String description() {
        return "First come, first served";
    }
}
