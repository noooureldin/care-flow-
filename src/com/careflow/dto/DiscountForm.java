package com.careflow.dto;

import com.careflow.model.DiscountType;

import java.math.BigDecimal;

public record DiscountForm(DiscountType type, BigDecimal value, String reason) {
}
