package com.careflow.model;

import java.math.BigDecimal;
import java.util.Objects;

public record Discount(DiscountType type, BigDecimal value, String reason) {

    public static final BigDecimal MAX_PERCENT = BigDecimal.valueOf(100);

    public Discount {
        Objects.requireNonNull(type, "type");
        Invariant.positive(Objects.requireNonNull(value, "value"), "Discount");
        if (type == DiscountType.PERCENTAGE && value.compareTo(MAX_PERCENT) > 0) {
            throw new IllegalArgumentException("A percentage discount cannot exceed " + MAX_PERCENT + "%");
        }
        reason = reason == null ? "" : reason;
    }
}
