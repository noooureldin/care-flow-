package com.careflow.validation.validators;

import com.careflow.dto.UserForm;
import com.careflow.validation.FieldCheck;
import com.careflow.validation.ValidationResult;
import com.careflow.validation.Validator;
import com.careflow.validation.rules.MaxLength;
import com.careflow.validation.rules.MinLength;
import com.careflow.validation.rules.NotBlank;
import com.careflow.validation.rules.NotNull;
import com.careflow.validation.rules.PasswordStrength;
import com.careflow.validation.rules.PersonName;
import com.careflow.validation.rules.Username;

import com.careflow.model.Role;

public final class UserValidator implements Validator<UserForm> {

    private final FieldCheck<String> username = FieldCheck.of("Username", new NotBlank(), new Username());
    private final FieldCheck<String> fullName =
            FieldCheck.of("Full name", new NotBlank(), new MinLength(3), new MaxLength(80), new PersonName());
    private final FieldCheck<Role> role = FieldCheck.of("Role", new NotNull());
    private final FieldCheck<String> requiredPassword = FieldCheck.of("Password", new NotBlank(), new PasswordStrength());
    private final FieldCheck<String> optionalPassword = FieldCheck.of("Password", new PasswordStrength());

    private final boolean passwordRequired;

    /** @param passwordRequired true when creating an account, false when editing one */
    public UserValidator(boolean passwordRequired) {
        this.passwordRequired = passwordRequired;
    }

    @Override
    public ValidationResult validate(UserForm form) {
        ValidationResult result = new ValidationResult();
        username.validate(form.username(), result);
        fullName.validate(form.fullName(), result);
        role.validate(form.role(), result);
        (passwordRequired ? requiredPassword : optionalPassword).validate(form.password(), result);
        return result;
    }
}
