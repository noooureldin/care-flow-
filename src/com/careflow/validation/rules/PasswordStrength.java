package com.careflow.validation.rules;

import com.careflow.util.Messages;
import com.careflow.validation.Rule;

import java.util.Optional;

/** At least 6 characters with at least one letter and one digit. */
public final class PasswordStrength implements Rule<String> {

    @Override
    public Optional<String> violation(String label, String value) {
        if (value == null || value.isEmpty()) {
            return Optional.empty();
        }
        boolean letter = value.chars().anyMatch(Character::isLetter);
        boolean digit = value.chars().anyMatch(Character::isDigit);
        if (value.length() < 6 || !letter || !digit) {
            return Optional.of(Messages.get("password-strength.must-be-at-least-characters", label));
        }
        return Optional.empty();
    }
}
