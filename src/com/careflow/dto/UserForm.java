package com.careflow.dto;

import com.careflow.model.Role;

/** {@code doctorId} is only used for DOCTOR accounts; {@code password} may be empty when editing. */
public record UserForm(String username, String fullName, Role role, String doctorId, String password) {
}
