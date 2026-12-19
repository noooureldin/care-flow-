package com.careflow.model;

import com.careflow.util.Money;

import java.math.BigDecimal;
import java.util.Objects;

public record InvoiceItem(ItemType type, String description, int quantity, BigDecimal unitPrice) {

    public InvoiceItem {
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(description, "description");
        Invariant.atLeast(quantity, 1, "Quantity");
        Invariant.notNegative(Objects.requireNonNull(unitPrice, "unitPrice"), "Unit price");
    }

    public BigDecimal amount() {
        return Money.scale(unitPrice.multiply(BigDecimal.valueOf(quantity)));
    }
}
