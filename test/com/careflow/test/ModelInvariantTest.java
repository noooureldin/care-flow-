package com.careflow.test;

import com.careflow.model.Discount;
import com.careflow.model.DiscountType;
import com.careflow.model.InvoiceItem;
import com.careflow.model.ItemType;
import com.careflow.model.Medication;
import com.careflow.model.Patient;
import com.careflow.model.Payment;
import com.careflow.model.PaymentMethod;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/** A model object cannot be built with a value that breaks its own rules. */
public class ModelInvariantTest {

    @Test
    public void medicationRejectsNegativeStockReorderLevelAndPrice() {
        Check.throwsException(IllegalArgumentException.class, () -> new Medication("M", "X", "", -1, 5, BigDecimal.ONE));
        Check.throwsException(IllegalArgumentException.class, () -> new Medication("M", "X", "", 1, -5, BigDecimal.ONE));
        Check.throwsException(IllegalArgumentException.class, () -> new Medication("M", "X", "", 1, 5, BigDecimal.valueOf(-1)));
    }

    @Test
    public void invoiceItemNeedsAPositiveQuantity() {
        Check.throwsException(IllegalArgumentException.class,
                () -> new InvoiceItem(ItemType.SERVICE, "Scan", 0, BigDecimal.TEN));
    }

    @Test
    public void paymentAndDiscountMustBeGreaterThanZero() {
        Check.throwsException(IllegalArgumentException.class,
                () -> new Payment(BigDecimal.ZERO, PaymentMethod.CASH, LocalDateTime.now(), "Tarek"));
        Check.throwsException(IllegalArgumentException.class,
                () -> new Discount(DiscountType.FIXED, BigDecimal.ZERO, "none"));
    }

    @Test
    public void patientNeedsANameAndAPossibleBirthDate() {
        LocalDate today = LocalDate.of(2026, 12, 12);
        Check.throwsException(IllegalArgumentException.class,
                () -> new Patient("P", " ", "010", "", today.minusYears(30), "", "", "", true, today));
        Check.throwsException(IllegalArgumentException.class,
                () -> new Patient("P", "Sara", "010", "", today.plusDays(1), "", "", "", true, today));
        Check.throwsException(IllegalArgumentException.class,
                () -> new Patient("P", "Sara", "010", "", today.minusYears(140), "", "", "", true, today));
        Check.throwsException(IllegalArgumentException.class,
                () -> new Patient("P", "Sara", "not-a-phone", "", today.minusYears(30), "Hoda Salem", "01144433322", "", true, today));
        Check.throwsException(IllegalArgumentException.class,
                () -> new Patient("P", "Sara 123", "01012345678", "", today.minusYears(30), "Hoda Salem", "01144433322", "", true, today));
    }
}
