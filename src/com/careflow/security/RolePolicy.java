package com.careflow.security;

import com.careflow.model.Role;

import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

import static com.careflow.security.Permission.*;

/** The single table that says what each role may do. Change a role's rights here and nowhere else. */
public final class RolePolicy {

    private final Map<Role, Set<Permission>> grants = new EnumMap<>(Role.class);

    public RolePolicy() {
        grants.put(Role.ADMIN, EnumSet.of(DASHBOARD_VIEW, PATIENT_VIEW, STAFF_VIEW, STAFF_MANAGE,
                APPOINTMENT_VIEW, QUEUE_VIEW, PHARMACY_VIEW, MEDICATION_LOOKUP, BILLING_VIEW, REPORTS_VIEW,
                CONSULTATION_VIEW, USERS_MANAGE, SETTINGS_MANAGE));
        grants.put(Role.RECEPTIONIST, EnumSet.of(DASHBOARD_VIEW, PATIENT_VIEW, PATIENT_EDIT, STAFF_VIEW,
                APPOINTMENT_VIEW, APPOINTMENT_MANAGE, QUEUE_VIEW, QUEUE_MANAGE));
        grants.put(Role.DOCTOR, EnumSet.of(DASHBOARD_VIEW, PATIENT_VIEW, STAFF_VIEW, APPOINTMENT_VIEW,
                QUEUE_VIEW, QUEUE_CALL, CONSULTATION_VIEW, CONSULTATION_PERFORM, MEDICATION_LOOKUP));
        grants.put(Role.PHARMACIST, EnumSet.of(DASHBOARD_VIEW, PHARMACY_VIEW, PHARMACY_DISPENSE,
                INVENTORY_MANAGE, MEDICATION_LOOKUP));
        grants.put(Role.ACCOUNTANT, EnumSet.of(DASHBOARD_VIEW, PATIENT_VIEW, BILLING_VIEW, BILLING_MANAGE,
                REPORTS_VIEW));
    }

    public boolean allows(Role role, Permission permission) {
        return grants.getOrDefault(role, Set.of()).contains(permission);
    }
}
