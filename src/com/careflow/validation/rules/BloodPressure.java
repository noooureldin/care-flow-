package com.careflow.validation.rules;

import com.careflow.util.Messages;
import com.careflow.validation.Rule;

import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Optional "systolic/diastolic" reading such as 120/80, with plausible ranges. */
public final class BloodPressure implements Rule<String> {

    private static final Pattern FORMAT = Pattern.compile("^(\\d{2,3})\\s*/\\s*(\\d{2,3})$");

    @Override
    public Optional<String> violation(String label, String value) {
        if (value == null || value.isBlank()) {
            return Optional.empty();
        }
        Matcher m = FORMAT.matcher(value.trim());
        if (!m.matches()) {
            return Optional.of(Messages.get("blood-pressure.must-look-like", label));
        }
        int systolic = Integer.parseInt(m.group(1));
        int diastolic = Integer.parseInt(m.group(2));
        if (systolic < 50 || systolic > 260 || diastolic < 30 || diastolic > 160 || systolic <= diastolic) {
            return Optional.of(Messages.get("blood-pressure.is-outside-the-plausible-range", label));
        }
        return Optional.empty();
    }
}
