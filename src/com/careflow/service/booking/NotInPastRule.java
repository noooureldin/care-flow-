package com.careflow.service.booking;

import com.careflow.util.Messages;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Optional;

public final class NotInPastRule extends BookingRule {

    private final Clock clock;

    public NotInPastRule(Clock clock) {
        this.clock = clock;
    }

    @Override
    protected Optional<String> verify(BookingContext c) {
        return LocalDateTime.of(c.date(), c.time()).isBefore(LocalDateTime.now(clock))
                ? Optional.of(Messages.get("not-in-past-rule.that-time-has-already-passed"))
                : Optional.empty();
    }
}
