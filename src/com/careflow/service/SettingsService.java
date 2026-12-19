package com.careflow.service;

import com.careflow.util.Messages;
import com.careflow.event.EventType;
import com.careflow.model.ActivityKind;
import com.careflow.model.SettingEntry;
import com.careflow.repository.SettingsRepository;
import com.careflow.util.Result;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** System configuration kept in the settings table, with defaults for anything not set yet. */
public final class SettingsService {

    public static final String HOSPITAL_NAME = "hospital.name";
    public static final String CURRENCY = "billing.currency";
    public static final String QUEUE_ORDERING = "queue.ordering";
    public static final String QUEUE_AGING_MINUTES = "queue.agingMinutes";
    public static final String QUEUE_MAX_MISSED_CALLS = "queue.maxMissedCalls";
    public static final String SENIOR_AGE = "queue.seniorAge";
    public static final String CHILD_AGE = "queue.childAge";
    public static final String BOOKING_HORIZON_DAYS = "booking.horizonDays";

    private static final Map<String, String> DEFAULTS = new LinkedHashMap<>();

    static {
        DEFAULTS.put(HOSPITAL_NAME, "CareFlow Hospital");
        DEFAULTS.put(CURRENCY, "EGP");
        DEFAULTS.put(QUEUE_ORDERING, "PRIORITY_AGING");
        DEFAULTS.put(QUEUE_AGING_MINUTES, "45");
        DEFAULTS.put(QUEUE_MAX_MISSED_CALLS, "2");
        DEFAULTS.put(SENIOR_AGE, "65");
        DEFAULTS.put(CHILD_AGE, "5");
        DEFAULTS.put(BOOKING_HORIZON_DAYS, "180");
    }

    private final SettingsRepository settings;
    private final UnitOfWork work;
    private final ActivityLog log;

    public SettingsService(SettingsRepository settings, UnitOfWork work, ActivityLog log) {
        this.settings = settings;
        this.work = work;
        this.log = log;
    }

    public String text(String key) {
        return settings.findById(key).map(SettingEntry::value).orElse(DEFAULTS.get(key));
    }

    public int number(String key) {
        try {
            return Integer.parseInt(text(key).trim());
        } catch (NumberFormatException e) {
            return Integer.parseInt(DEFAULTS.get(key));
        }
    }

    public Map<String, String> all() {
        Map<String, String> result = new LinkedHashMap<>();
        for (String key : DEFAULTS.keySet()) {
            result.put(key, text(key));
        }
        return result;
    }

    public Result<Map<String, String>> update(Map<String, String> changes) {
        List<String> problems = new ArrayList<>();
        for (Map.Entry<String, String> change : changes.entrySet()) {
            checkValue(change.getKey(), change.getValue()).ifPresent(problems::add);
        }
        if (!problems.isEmpty()) {
            return Result.fail(problems);
        }
        return work.run(() -> {
            changes.forEach((key, value) -> settings.save(new SettingEntry(key, value.trim())));
            log.record(ActivityKind.ADMIN, "System settings updated");
            return Result.ok(all());
        }, EventType.SETTINGS);
    }

    private java.util.Optional<String> checkValue(String key, String value) {
        if (!DEFAULTS.containsKey(key)) {
            return java.util.Optional.of(Messages.get("settings-service.unknown-setting", key));
        }
        String v = value == null ? "" : value.trim();
        return switch (key) {
            case HOSPITAL_NAME -> v.length() < 2 || v.length() > 60
                    ? java.util.Optional.of(Messages.get("settings-service.hospital-name-must-be-characters")) : java.util.Optional.empty();
            case CURRENCY -> v.matches("[A-Za-z]{2,4}")
                    ? java.util.Optional.empty() : java.util.Optional.of(Messages.get("settings-service.currency-must-be-letters-for"));
            case QUEUE_ORDERING -> List.of("FIFO", "PRIORITY", "PRIORITY_AGING").contains(v)
                    ? java.util.Optional.empty() : java.util.Optional.of(Messages.get("settings-service.queue-ordering-must-be-fifo"));
            case QUEUE_AGING_MINUTES -> range(key, v, 5, 240, "Queue aging interval");
            case QUEUE_MAX_MISSED_CALLS -> range(key, v, 1, 5, "Missed calls allowed");
            case SENIOR_AGE -> range(key, v, 50, 100, "Senior priority age");
            case CHILD_AGE -> range(key, v, 0, 12, "Child priority age");
            case BOOKING_HORIZON_DAYS -> range(key, v, 7, 730, "Booking horizon");
            default -> java.util.Optional.empty();
        };
    }

    private java.util.Optional<String> range(String key, String value, int min, int max, String label) {
        try {
            int n = Integer.parseInt(value);
            if (n < min || n > max) {
                return java.util.Optional.of(Messages.get("amount-between.must-be-between-and", label, min, max));
            }
            return java.util.Optional.empty();
        } catch (NumberFormatException e) {
            return java.util.Optional.of(Messages.get("integer-text.must-be-a-whole-number", label));
        }
    }
}
