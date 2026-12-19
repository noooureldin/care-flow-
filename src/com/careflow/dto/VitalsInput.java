package com.careflow.dto;

/** Vital signs exactly as typed (text); parsed only after validation succeeds. */
public record VitalsInput(String bloodPressure, String heartRate, String temperature, String oxygen) {

    public static final VitalsInput EMPTY = new VitalsInput("", "", "", "");
}
