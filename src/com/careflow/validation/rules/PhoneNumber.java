package com.careflow.validation.rules;

import com.careflow.util.Messages;
import com.careflow.validation.Rule;

import java.util.Optional;
import java.util.regex.Pattern;

/** 8 to 15 digits, optionally starting with '+'. Spaces, dashes and brackets are ignored. */
public final class PhoneNumber implements Rule<String> {

    private static final Pattern DIGITS = Pattern.compile("^\\+?\\d{8,15}$");

    /** The phone number reduced to digits (and a leading '+'), as it is compared and stored. */
    public static String normalise(String raw) {
        return raw == null ? "" : raw.replaceAll("[\\s\\-()]", "");
    }

    @Override
    public Optional<String> violation(String label, String value) {
        if (value == null || value.isBlank() || DIGITS.matcher(normalise(value)).matches()) {
            return Optional.empty();
        }
        return Optional.of(Messages.get("phone-number.must-have-to-digits-for", label));
    }
}
