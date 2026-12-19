package com.careflow.service;

import com.careflow.event.EventBus;
import com.careflow.event.EventType;
import com.careflow.repository.DataStore;
import com.careflow.util.Result;

import java.util.function.Supplier;

/**
 * Runs a business operation all-or-nothing and announces the outcome.
 * Every service that changes data goes through here, so persistence,
 * rollback and change notification are written exactly once.
 */
public final class UnitOfWork {

    private final DataStore store;
    private final EventBus bus;

    public UnitOfWork(DataStore store, EventBus bus) {
        this.store = store;
        this.bus = bus;
    }

    /**
     * @param work   the change; return a failed result to abort and roll back
     * @param events areas to announce on success (after the data has been saved)
     */
    public <T> Result<T> run(Supplier<Result<T>> work, EventType... events) {
        Result<T> outcome = store.transact(work);
        if (outcome.isOk()) {
            for (EventType type : events) {
                bus.publish(type, "");
            }
        }
        return outcome;
    }
}
