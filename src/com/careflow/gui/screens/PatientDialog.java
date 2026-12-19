package com.careflow.gui.screens;

import com.careflow.util.Messages;
import com.careflow.dto.PatientForm;
import com.careflow.facade.PatientOperations;
import com.careflow.gui.components.DateField;
import com.careflow.gui.components.Fields;
import com.careflow.gui.components.FormDialog;
import com.careflow.gui.support.UiResults;
import com.careflow.model.Patient;
import com.careflow.util.Result;

import javax.swing.JTextField;
import java.awt.Component;
import java.awt.Dimension;
import java.util.Optional;

/** Register a new patient or edit an existing one. Validation lives in the validators, not here. */
final class PatientDialog {

    private PatientDialog() {
    }

    static boolean open(Component parent, PatientOperations hospital, Optional<Patient> existing) {
        Patient p = existing.orElse(null);
        JTextField name = Fields.text(20);
        JTextField phone = Fields.text(10);
        JTextField address = Fields.text(20);
        DateField birth = new DateField(p == null ? null : p.dateOfBirth());
        JTextField contactName = Fields.text(10);
        JTextField contactPhone = Fields.text(10);
        JTextField allergies = Fields.text(20);
        if (p != null) {
            name.setText(p.fullName());
            phone.setText(p.phone());
            address.setText(p.address());
            contactName.setText(p.emergencyContactName());
            contactPhone.setText(p.emergencyContactPhone());
            allergies.setText(p.allergies());
        }
        Fields.Form form = new Fields.Form()
                .add("Full name", name)
                .addPair("Phone", phone, "Date of birth (yyyy-mm-dd)", birth)
                .add("Address", address)
                .addPair("Emergency contact", contactName, "Emergency phone", contactPhone)
                .add("Allergies (optional)", allergies);
        form.setPreferredSize(new Dimension(480, 330));

        return FormDialog.show(parent, p == null ? "Register patient" : "Edit patient", p == null ? "Register" : "Save",
                form, () -> {
                    if (birth.isMalformed()) {
                        return Result.fail(Messages.get("patient-dialog.date-of-birth-must-be"));
                    }
                    PatientForm data = new PatientForm(name.getText(), phone.getText(), address.getText(),
                            birth.dateOrNull(), contactName.getText(), contactPhone.getText(), allergies.getText());
                    Result<Patient> result = p == null ? hospital.registerPatient(data) : hospital.updatePatient(p.id(), data);
                    if (result.isOk()) {
                        UiResults.report(parent, result, p == null ? Messages.get("patient-dialog.patient-registered", result.get().id()) : Messages.get("patient-dialog.patient-updated"));
                    }
                    return result;
                });
    }
}
