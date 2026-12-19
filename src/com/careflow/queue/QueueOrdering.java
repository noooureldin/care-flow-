package com.careflow.queue;

import com.careflow.model.QueueEntry;

import java.time.LocalDateTime;
import java.util.Comparator;

/**
 * Strategy pattern: the rule that decides who is called next. The queue
 * service only knows this interface, so hospital rules can change (or be
 * chosen in the settings) without touching the queue logic.
 */
public interface QueueOrdering {

    /** Orders waiting patients; the smallest element is called first. */
    Comparator<QueueEntry> comparator(LocalDateTime now);

    String description();
}
