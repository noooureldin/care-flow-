package com.careflow.validation.rules;

import com.careflow.util.Messages;
import com.careflow.validation.Rule;

import java.util.Optional;
import java.util.regex.Pattern;

/** Letters (any language), spaces, dots, apostrophes and hyphens; no digits or symbols. */
public final class PersonName implements Rule<String> {

    private static final Pattern ALLOWED = Pattern.compile("^[\\p{L}][\\p{L} .'\\-]*$");

    @Override
    public Optional<String> violation(String label, String value) {
        if (value == null || value.isBlank() || ALLOWED.matcher(value.trim()).matches()) {
            return Optional.empty();
        }
        return Optional.of(Messages.get("person-name.may-contain-letters-spaces-dots", label));
    }
}
