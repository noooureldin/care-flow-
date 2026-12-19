package com.careflow.dto;

import java.math.BigDecimal;

public record MedicationForm(String name, String category, Integer stock, Integer reorderLevel, BigDecimal unitPrice) {
}
