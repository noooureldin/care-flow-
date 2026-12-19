package com.careflow.service;

import com.careflow.dto.VitalsInput;
import com.careflow.model.VitalSigns;

/** Converts already-validated text into numbers. It does no checking of its own; validation happens first. */
public final class VitalSignsParser {

    private VitalSignsParser() {
    }

    public static VitalSigns parse(VitalsInput input) {
        if (input == null) {
            return VitalSigns.NONE;
        }
        return new VitalSigns(
                input.bloodPressure() == null ? "" : input.bloodPressure().replaceAll("\\s+", ""),
                integer(input.heartRate()),
                decimal(input.temperature()),
                integer(input.oxygen()));
    }

    private static Integer integer(String text) {
        return text == null || text.isBlank() ? null : Integer.valueOf(text.trim());
    }

    private static Double decimal(String text) {
        return text == null || text.isBlank() ? null : Double.valueOf(text.trim());
    }
}
