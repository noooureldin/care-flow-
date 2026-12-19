package com.careflow.gui.components;

/** A table cell value that is drawn as a coloured pill. */
public record Chip(String text, Tone tone) {
    @Override
    public String toString() {
        return text;
    }
}
