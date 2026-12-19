package com.careflow.validation.validators;

import com.careflow.model.Department;
import com.careflow.dto.DepartmentForm;
import com.careflow.validation.FieldCheck;
import com.careflow.validation.ValidationResult;
import com.careflow.validation.Validator;
import com.careflow.validation.rules.MaxLength;

public final class DepartmentValidator implements Validator<DepartmentForm> {

    private final FieldCheck<String> description = FieldCheck.of("Description", new MaxLength(200));

    @Override
    public ValidationResult validate(DepartmentForm form) {
        ValidationResult result = new ValidationResult();
        Department.NAME.validate(form.name(), result);
        description.validate(form.description(), result);
        return result;
    }
}
