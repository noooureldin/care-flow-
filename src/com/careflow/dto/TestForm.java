package com.careflow.dto;

import java.math.BigDecimal;

/** A medical test the doctor wants to request, with its price. */
public record TestForm(String name, BigDecimal price) {
}
