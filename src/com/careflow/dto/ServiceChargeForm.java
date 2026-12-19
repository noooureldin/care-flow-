package com.careflow.dto;

import java.math.BigDecimal;

public record ServiceChargeForm(String description, Integer quantity, BigDecimal unitPrice) {
}
