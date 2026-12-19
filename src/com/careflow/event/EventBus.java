package com.careflow.event;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Observer pattern. Services publish an event after they change data; the
 * GUI screens that show that data subscribe and refresh themselves. Services
 * know nothing about screens, and screens never poll.
 *
 * <p>This is an ordinary object handed to whoever needs it (constructor
 * injection), not a Singleton, so every test and every run has its own bus.
 */
public final class EventBus {

    private final Map<EventType, List<HospitalListener>> listeners = new EnumMap<>(EventType.class);

    public void subscribe(HospitalListener listener, EventType... types) {
        for (EventType type : types) {
            listeners.computeIfAbsent(type, t -> new CopyOnWriteArrayList<>()).add(listener);
        }
    }

    public void unsubscribe(HospitalListener listener) {
        for (List<HospitalListener> list : listeners.values()) {
            list.remove(listener);
        }
    }

    public void publish(EventType type, String message) {
        HospitalEvent event = new HospitalEvent(type, message);
        for (HospitalListener listener : new ArrayList<>(listeners.getOrDefault(type, List.of()))) {
            try {
                listener.onEvent(event);
            } catch (RuntimeException ignored) {
                // one faulty listener must never stop the others or fail the business operation
            }
        }
    }
}
