package com.careflow.validation.validators;

import com.careflow.dto.LoginForm;
import com.careflow.validation.FieldCheck;
import com.careflow.validation.ValidationResult;
import com.careflow.validation.Validator;
import com.careflow.validation.rules.NotBlank;

public final class LoginValidator implements Validator<LoginForm> {

    private final FieldCheck<String> username = FieldCheck.of("Username", new NotBlank());
    private final FieldCheck<String> password = FieldCheck.of("Password", new NotBlank());

    @Override
    public ValidationResult validate(LoginForm form) {
        ValidationResult result = new ValidationResult();
        username.validate(form.username(), result);
        password.validate(form.password(), result);
        return result;
    }
}
