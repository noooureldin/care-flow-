package com.careflow.gui.support;

import com.careflow.util.Messages;
import java.math.BigDecimal;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;

/**
 * Turns typed text into numbers and times. Blank text becomes null (the validators then say
 * the field is required); text that is not a number or time is reported here as unreadable,
 * so the user is never told "required" about a field they did fill in.
 */
public final class Inputs {

    private final List<String> unreadable = new ArrayList<>();

    public Integer integer(String label, String text) {
        if (text == null || text.isBlank()) {
            return null;
        }
        try {
            return Integer.valueOf(text.trim());
        } catch (NumberFormatException e) {
            unreadable.add(Messages.get("integer-text.must-be-a-whole-number", label));
            return null;
        }
    }

    public BigDecimal decimal(String label, String text) {
        if (text == null || text.isBlank()) {
            return null;
        }
        try {
            return new BigDecimal(text.trim().replace(',', '.'));
        } catch (NumberFormatException e) {
            unreadable.add(Messages.get("decimal-text.must-be-a-number", label));
            return null;
        }
    }

    public LocalTime time(String label, String text) {
        if (text == null || text.isBlank()) {
            return null;
        }
        try {
            return LocalTime.parse(text.trim());
        } catch (DateTimeParseException e) {
            unreadable.add(Messages.get("inputs.must-be-written-as-hh", label));
            return null;
        }
    }

    public boolean hasProblems() {
        return !unreadable.isEmpty();
    }

    public List<String> problems() {
        return List.copyOf(unreadable);
    }
}
