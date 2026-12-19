package com.careflow.util;

/** Small helpers for how people and doctors are written on screen. */
public final class DisplayNames {

    private DisplayNames() {
    }

    /** Collapses repeated spaces and trims. */
    public static String clean(String text) {
        return text == null ? "" : text.trim().replaceAll("\\s+", " ");
    }

    /** Doctors are stored without a title and always shown as "Dr. Name". */
    public static String doctor(String storedName) {
        return "Dr. " + storedName;
    }

    /** Removes a leading "Dr" / "Dr." typed by the user, so the title is never doubled. */
    public static String stripDoctorTitle(String typedName) {
        return clean(typedName).replaceFirst("(?i)^dr\\.?\\s+", "");
    }

    public static String initials(String name) {
        String[] parts = clean(name).split(" ");
        StringBuilder out = new StringBuilder();
        for (String part : parts) {
            if (!part.isEmpty() && out.length() < 2) {
                out.append(Character.toUpperCase(part.charAt(0)));
            }
        }
        return out.toString();
    }
}
