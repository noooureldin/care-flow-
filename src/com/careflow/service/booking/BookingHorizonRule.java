package com.careflow.service.booking;

import com.careflow.util.Messages;
import java.time.Clock;
import java.time.LocalDate;
import java.util.Optional;
import java.util.function.IntSupplier;

/** Appointments can only be booked a limited number of days ahead (a system setting). */
public final class BookingHorizonRule extends BookingRule {

    private final Clock clock;
    private final IntSupplier horizonDays;

    public BookingHorizonRule(Clock clock, IntSupplier horizonDays) {
        this.clock = clock;
        this.horizonDays = horizonDays;
    }

    @Override
    protected Optional<String> verify(BookingContext c) {
        int limit = horizonDays.getAsInt();
        return c.date().isAfter(LocalDate.now(clock).plusDays(limit))
                ? Optional.of(Messages.get("booking-horizon-rule.appointments-can-be-booked-at", limit))
                : Optional.empty();
    }
}
