package com.careflow.validation.rules;

import com.careflow.util.Messages;
import com.careflow.validation.Rule;

import java.time.Clock;
import java.time.LocalDate;
import java.util.Optional;

public final class NotInFuture implements Rule<LocalDate> {

    private final Clock clock;

    public NotInFuture(Clock clock) {
        this.clock = clock;
    }

    @Override
    public Optional<String> violation(String label, LocalDate value) {
        if (value != null && value.isAfter(LocalDate.now(clock))) {
            return Optional.of(Messages.get("not-in-future.cannot-be-in-the-future", label));
        }
        return Optional.empty();
    }
}
