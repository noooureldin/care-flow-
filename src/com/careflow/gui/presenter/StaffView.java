package com.careflow.gui.presenter;

/**
 * The two lists on the Doctors and Departments screen. Everything that differs
 * between them in wording lives here, so the screen has one code path and asks
 * the view for the text instead of repeating an if/else per label.
 */
public enum StaffView {
    DOCTORS("Doctor", "Select a doctor to see their profile."),
    DEPARTMENTS("Department", "Select a department to see its team.");

    private final String noun;
    private final String emptyPrompt;

    StaffView(String noun, String emptyPrompt) {
        this.noun = noun;
        this.emptyPrompt = emptyPrompt;
    }

    public String addLabel() {
        return "Add " + noun.toLowerCase();
    }

    public String profileTitle() {
        return noun + " profile";
    }

    public String emptyPrompt() {
        return emptyPrompt;
    }

    /** The label of the button that switches a record on or off. */
    public static String toggleLabel(boolean active) {
        return active ? "Deactivate" : "Reactivate";
    }

    /** The message shown after the switch; {@code wasActive} is the state before it. */
    public String toggledMessage(boolean wasActive) {
        return noun + (wasActive ? " deactivated" : " reactivated");
    }

    public static String teamSize(int doctors) {
        return doctors + (doctors == 1 ? " doctor" : " doctors");
    }
}
