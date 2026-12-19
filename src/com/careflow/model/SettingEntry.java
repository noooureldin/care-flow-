package com.careflow.model;

/** One system configuration value; the key doubles as the id. */
public record SettingEntry(String id, String value) implements Identifiable {
}
