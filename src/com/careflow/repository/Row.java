package com.careflow.repository;

import com.careflow.util.Messages;
import com.careflow.exception.DataFormatException;
import com.careflow.util.Csv;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;

/**
 * Typed reader over one parsed CSV record. Every accessor reports a bad value
 * as a {@link DataFormatException}, so a damaged row is rejected as a whole
 * instead of producing a half-valid object.
 */
final class Row {

    private final String[] fields;

    Row(String[] fields) {
        this.fields = fields;
    }

    /** Builds the stored form of a record from its values. */
    static String[] of(Object... values) {
        String[] out = new String[values.length];
        for (int i = 0; i < values.length; i++) {
            Object v = values[i];
            out[i] = v == null ? "" : v instanceof BigDecimal b ? b.toPlainString() : v.toString();
        }
        return out;
    }

    String text(int index) {
        if (index >= fields.length) {
            throw new DataFormatException(Messages.get("row.missing-column", index));
        }
        return fields[index];
    }

    int integer(int index) {
        try {
            return Integer.parseInt(text(index).trim());
        } catch (NumberFormatException e) {
            throw new DataFormatException(Messages.get("row.column-is-not-a-number", index, text(index)));
        }
    }

    Integer optionalInteger(int index) {
        return text(index).isBlank() ? null : integer(index);
    }

    Double optionalDecimal(int index) {
        if (text(index).isBlank()) {
            return null;
        }
        try {
            return Double.parseDouble(text(index).trim());
        } catch (NumberFormatException e) {
            throw new DataFormatException(Messages.get("row.column-is-not-a-number", index, text(index)));
        }
    }

    BigDecimal money(int index) {
        try {
            return new BigDecimal(text(index).trim());
        } catch (NumberFormatException e) {
            throw new DataFormatException(Messages.get("row.column-is-not-an-amount", index, text(index)));
        }
    }

    boolean flag(int index) {
        return Boolean.parseBoolean(text(index).trim());
    }

    LocalDate date(int index) {
        try {
            return LocalDate.parse(text(index).trim());
        } catch (DateTimeParseException e) {
            throw new DataFormatException(Messages.get("row.column-is-not-a-date", index, text(index)));
        }
    }

    LocalTime time(int index) {
        try {
            return LocalTime.parse(text(index).trim());
        } catch (DateTimeParseException e) {
            throw new DataFormatException(Messages.get("row.column-is-not-a-time", index, text(index)));
        }
    }

    LocalDateTime dateTime(int index) {
        try {
            return LocalDateTime.parse(text(index).trim());
        } catch (DateTimeParseException e) {
            throw new DataFormatException(Messages.get("row.column-is-not-a-timestamp", index, text(index)));
        }
    }

    LocalDateTime optionalDateTime(int index) {
        return text(index).isBlank() ? null : dateTime(index);
    }

    <E extends Enum<E>> E choice(Class<E> type, int index) {
        try {
            return Enum.valueOf(type, text(index).trim());
        } catch (IllegalArgumentException e) {
            throw new DataFormatException(Messages.get("row.column-is-not-a-valid", index, type.getSimpleName(), text(index)));
        }
    }

    /** A column holding several nested records (see {@link Csv#packRecords}). */
    List<Row> nested(int index) {
        List<Row> rows = new ArrayList<>();
        try {
            for (String[] record : Csv.unpackRecords(text(index))) {
                rows.add(new Row(record));
            }
        } catch (IllegalArgumentException e) {
            throw new DataFormatException(Messages.get("row.column-has-malformed-nested-data", index));
        }
        return rows;
    }
}
