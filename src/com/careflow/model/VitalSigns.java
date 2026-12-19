package com.careflow.model;

/** Measurements taken during a consultation. Any value may be absent (null). */
public record VitalSigns(String bloodPressure, Integer heartRate, Double temperature, Integer oxygenSaturation) {

    public static final VitalSigns NONE = new VitalSigns("", null, null, null);

    public VitalSigns {
        bloodPressure = bloodPressure == null ? "" : bloodPressure;
    }

    public boolean isEmpty() {
        return bloodPressure.isEmpty() && heartRate == null && temperature == null && oxygenSaturation == null;
    }
}
