package com.careflow.app;

import com.careflow.event.EventBus;
import com.careflow.facade.HospitalOperations;

import java.util.List;
import java.util.function.Supplier;

/**
 * What the user interface receives from the composition root: the one object it
 * calls ({@code hospital}), the bus it listens on, and any warnings found while loading data.
 */
public record Application(HospitalOperations hospital, EventBus events, List<String> loadWarnings,
                          Supplier<HospitalOperations> sessions) {

    /** Another user working on the same hospital data with a sign-in of their own. */
    public HospitalOperations newSession() {
        return sessions.get();
    }
}
