package com.careflow.billing;

import com.careflow.model.InvoiceItem;
import com.careflow.util.Money;

import java.math.BigDecimal;
import java.util.List;

/** Concrete component: the sum of all invoice items before any discount. */
public final class ItemsSubtotal implements Priced {

    private final List<InvoiceItem> items;

    public ItemsSubtotal(List<InvoiceItem> items) {
        this.items = items;
    }

    @Override
    public BigDecimal amount() {
        BigDecimal sum = Money.ZERO;
        for (InvoiceItem item : items) {
            sum = sum.add(item.amount());
        }
        return Money.scale(sum);
    }
}
