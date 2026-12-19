package com.careflow.service;

import com.careflow.repository.QueueRepository;

import java.time.LocalDate;

/** Hands out queue tokens Q-001, Q-002, ... which start again every day. */
public final class TokenGenerator {

    private final QueueRepository queue;

    public TokenGenerator(QueueRepository queue) {
        this.queue = queue;
    }

    public String nextFor(LocalDate day) {
        int highest = queue.findForDay(day).stream()
                .map(e -> e.token().replaceAll("\\D", ""))
                .filter(digits -> !digits.isEmpty())
                .mapToInt(Integer::parseInt)
                .max()
                .orElse(0);
        return String.format("Q-%03d", highest + 1);
    }
}
