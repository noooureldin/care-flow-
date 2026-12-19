package com.careflow.model;

import java.math.BigDecimal;

/** A medical test requested by a doctor; the price is billed when the visit completes. */
public record TestRequest(String name, BigDecimal price) {
}
