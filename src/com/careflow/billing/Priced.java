package com.careflow.billing;

import java.math.BigDecimal;

/** Component of the Decorator pattern: anything that has a monetary amount. */
public interface Priced {

    BigDecimal amount();
}
