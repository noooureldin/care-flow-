package com.careflow.util;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.Locale;

/** Money helpers. All amounts are {@link BigDecimal} with two decimal places. */
public final class Money {

    public static final BigDecimal ZERO = scale(BigDecimal.ZERO);

    private Money() {
    }

    public static BigDecimal scale(BigDecimal value) {
        return value.setScale(2, RoundingMode.HALF_UP);
    }

    public static BigDecimal of(long units) {
        return scale(BigDecimal.valueOf(units));
    }

    /** Formats as "EGP 1,240" (whole amounts) or "EGP 1,240.50". */
    public static String format(BigDecimal amount, String currency) {
        BigDecimal v = scale(amount);
        boolean whole = v.stripTrailingZeros().scale() <= 0;
        DecimalFormat f = new DecimalFormat(whole ? "#,##0" : "#,##0.00",
                DecimalFormatSymbols.getInstance(Locale.ENGLISH));
        return currency + " " + f.format(v);
    }
}
