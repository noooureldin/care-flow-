package com.careflow.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Objects;

public record Payment(
        BigDecimal amount,
        PaymentMethod method,
        LocalDateTime paidAt,
        String receivedBy) {

    public Payment {
        Invariant.positive(Objects.requireNonNull(amount, "amount"), "Payment");
        Objects.requireNonNull(method, "method");
        Objects.requireNonNull(paidAt, "paidAt");
        receivedBy = receivedBy == null ? "" : receivedBy;
    }
}
