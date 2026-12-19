package com.careflow.model;

import com.careflow.validation.FieldCheck;
import com.careflow.validation.rules.MaxLength;
import com.careflow.validation.rules.NotBlank;

import java.math.BigDecimal;
import java.util.Objects;

public record Medication(
        String id,
        String name,
        String category,
        int stock,
        int reorderLevel,
        BigDecimal unitPrice) implements Identifiable {

    public static final FieldCheck<String> NAME =
            FieldCheck.of("Medication name", new NotBlank(), new MaxLength(80));

    public Medication {
        Objects.requireNonNull(id, "id");
        NAME.require(name);
        Objects.requireNonNull(unitPrice, "unitPrice");
        Invariant.atLeast(stock, 0, "Stock");
        Invariant.atLeast(reorderLevel, 0, "Reorder level");
        Invariant.notNegative(unitPrice, "Unit price");
        category = category == null ? "" : category;
    }

    public StockLevel level() {
        if (stock == 0) {
            return StockLevel.OUT_OF_STOCK;
        }
        return stock <= reorderLevel ? StockLevel.LOW_STOCK : StockLevel.IN_STOCK;
    }

    public Medication withStock(int newStock) {
        return new Medication(id, name, category, newStock, reorderLevel, unitPrice);
    }
}
