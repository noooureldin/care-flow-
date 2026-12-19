package com.careflow.billing;

import com.careflow.util.Money;

import java.math.BigDecimal;

public final class PercentageDiscount extends DiscountDecorator {

    private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);
    private final BigDecimal percent;

    public PercentageDiscount(Priced inner, BigDecimal percent) {
        super(inner);
        this.percent = percent;
    }

    @Override
    public BigDecimal amount() {
        BigDecimal base = inner.amount();
        BigDecimal reduction = base.multiply(percent).divide(HUNDRED);
        return Money.scale(base.subtract(Money.scale(reduction)));
    }
}
