package com.careflow.service;

import com.careflow.dto.QueueSnapshot;
import com.careflow.dto.QueueView;
import com.careflow.model.QueueEntry;
import com.careflow.model.QueueStatus;
import com.careflow.queue.QueueOrdering;
import com.careflow.repository.QueueRepository;

import java.time.Clock;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/** Builds the live queue shown on screen: who is waiting, called or inside, and for how long. */
public final class QueueQueryService {

    private final QueueRepository queue;
    private final Supplier<QueueOrdering> ordering;
    private final ViewAssembler views;
    private final Clock clock;

    public QueueQueryService(QueueRepository queue, Supplier<QueueOrdering> ordering, ViewAssembler views, Clock clock) {
        this.queue = queue;
        this.ordering = ordering;
        this.views = views;
        this.clock = clock;
    }

    /** The doctor a queue entry belongs to, used for ownership checks. */
    public java.util.Optional<String> doctorOf(String queueEntryId) {
        return queue.findById(queueEntryId).map(QueueEntry::doctorId);
    }

    /** @param doctorId restrict to one doctor, or null for the whole hospital */
    public QueueSnapshot snapshot(String doctorId) {
        LocalDateTime now = LocalDateTime.now(clock);
        List<QueueEntry> today = queue.findForDay(LocalDate.now(clock));
        today.removeIf(e -> !e.status().isActive() || (doctorId != null && !e.doctorId().equals(doctorId)));

        Map<String, Integer> positions = new HashMap<>();
        Map<String, List<QueueEntry>> waitingByDoctor = new HashMap<>();
        for (QueueEntry e : today) {
            if (e.status() == QueueStatus.WAITING) {
                waitingByDoctor.computeIfAbsent(e.doctorId(), k -> new ArrayList<>()).add(e);
            }
        }
        for (List<QueueEntry> waiting : waitingByDoctor.values()) {
            waiting.sort(ordering.get().comparator(now));
            for (int i = 0; i < waiting.size(); i++) {
                positions.put(waiting.get(i).id(), i + 1);
            }
        }

        today.sort(Comparator.comparing(QueueEntry::token));
        List<QueueView> rows = new ArrayList<>();
        int waitingCount = 0;
        int called = 0;
        int inside = 0;
        long totalWait = 0;
        for (QueueEntry e : today) {
            long waited = Math.max(0, Duration.between(e.queuedAt(), now).toMinutes());
            rows.add(new QueueView(e, views.patientName(e.patientId()), views.doctorName(e.doctorId()),
                    positions.getOrDefault(e.id(), 0), waited));
            switch (e.status()) {
                case WAITING -> {
                    waitingCount++;
                    totalWait += waited;
                }
                case CALLED -> called++;
                case IN_CONSULTATION -> inside++;
                default -> { }
            }
        }
        long average = waitingCount == 0 ? 0 : Math.round((double) totalWait / waitingCount);
        return new QueueSnapshot(rows, waitingCount, called, inside, average);
    }
}
