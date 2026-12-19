package com.careflow.model;

import com.careflow.validation.FieldCheck;
import com.careflow.validation.rules.MaxLength;
import com.careflow.validation.rules.MinLength;
import com.careflow.validation.rules.NotBlank;

import java.util.Objects;

/**
 * A hospital department. Departments are plain data rather than an enum, so a
 * new department can be added at run time without touching any existing code.
 */
public record Department(String id, String name, String description, boolean active) implements Identifiable {

    public static final FieldCheck<String> NAME =
            FieldCheck.of("Department name", new NotBlank(), new MinLength(2), new MaxLength(50));

    public Department {
        Objects.requireNonNull(id, "id");
        NAME.require(name);
        description = description == null ? "" : description;
    }

    public Department withActive(boolean value) {
        return new Department(id, name, description, value);
    }
}
