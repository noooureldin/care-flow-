package com.careflow.validation.rules;

import com.careflow.util.Messages;
import com.careflow.validation.Rule;

import java.time.Clock;
import java.time.LocalDate;
import java.util.Optional;

public final class NotInPast implements Rule<LocalDate> {

    private final Clock clock;

    public NotInPast(Clock clock) {
        this.clock = clock;
    }

    @Override
    public Optional<String> violation(String label, LocalDate value) {
        if (value != null && value.isBefore(LocalDate.now(clock))) {
            return Optional.of(Messages.get("not-in-past.cannot-be-in-the-past", label));
        }
        return Optional.empty();
    }
}
