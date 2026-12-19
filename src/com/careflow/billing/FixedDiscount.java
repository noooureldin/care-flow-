package com.careflow.billing;

import com.careflow.util.Money;

import java.math.BigDecimal;

public final class FixedDiscount extends DiscountDecorator {

    private final BigDecimal value;

    public FixedDiscount(Priced inner, BigDecimal value) {
        super(inner);
        this.value = value;
    }

    @Override
    public BigDecimal amount() {
        BigDecimal result = inner.amount().subtract(value);
        return result.signum() < 0 ? Money.ZERO : Money.scale(result);
    }
}
