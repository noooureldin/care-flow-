package com.careflow.security;

/** Fine-grained rights. Roles are just named sets of permissions (see {@link RolePolicy}). */
public enum Permission {
    DASHBOARD_VIEW,
    PATIENT_VIEW,
    PATIENT_EDIT,
    STAFF_VIEW,
    STAFF_MANAGE,
    APPOINTMENT_VIEW,
    APPOINTMENT_MANAGE,
    QUEUE_VIEW,
    QUEUE_MANAGE,
    QUEUE_CALL,
    CONSULTATION_VIEW,
    CONSULTATION_PERFORM,
    MEDICATION_LOOKUP,
    PHARMACY_VIEW,
    PHARMACY_DISPENSE,
    INVENTORY_MANAGE,
    BILLING_VIEW,
    BILLING_MANAGE,
    REPORTS_VIEW,
    USERS_MANAGE,
    SETTINGS_MANAGE
}
