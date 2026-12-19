package com.careflow.test;

import com.careflow.dto.UserForm;
import com.careflow.model.Doctor;
import com.careflow.model.Role;
import com.careflow.security.Permission;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Login, role-based access and doctor ownership. */
public class SecurityTest {

    private final Fixture f = new Fixture();

    @Test
    public void everythingNeedsASignIn() {
        Check.rejected(f.hospital.dashboard(), "sign in");
        Check.rejected(f.hospital.searchPatients("", false), "sign in");
    }

    @Test
    public void wrongPasswordAndUnknownUserGetTheSameMessage() {
        var wrongPassword = f.hospital.login("admin", "nope12345");
        var unknownUser = f.hospital.login("nobody", "careflow1");
        Check.that(wrongPassword.isFailure() && unknownUser.isFailure(), "both must fail");
        Check.equal(wrongPassword.errors(), unknownUser.errors());
    }

    @Test
    public void blankCredentialsAreRefused() {
        Check.that(f.hospital.login("", "").isFailure(), "blank");
    }

    @Test
    public void receptionistCannotManageUsers() {
        f.signIn("reception");
        Check.rejected(f.hospital.users(), "access denied");
        Check.that(!f.hospital.can(Permission.USERS_MANAGE), "permission table");
    }

    @Test
    public void onlyAccountantsTakePayments() {
        f.signIn("reception");
        Check.rejected(f.hospital.recordPayment("INV-2026-0001", BigDecimal.TEN, com.careflow.model.PaymentMethod.CASH), "access denied");
        f.signIn("pharmacist");
        Check.rejected(f.hospital.recordPayment("INV-2026-0001", BigDecimal.TEN, com.careflow.model.PaymentMethod.CASH), "access denied");
    }

    @Test
    public void pharmacistCannotBookOrRegister() {
        f.signIn("pharmacist");
        Check.rejected(f.hospital.registerPatient(new com.careflow.dto.PatientForm("Dina Farag", "01255566677", "Road 1",
                LocalDate.of(1990, 1, 1), "Hoda Salem", "01144433322", "")), "access denied");
    }

    @Test
    public void doctorCannotTouchAnotherDoctorsQueue() {
        f.signIn("admin");
        Doctor ahmed = f.doctorNamed("Ahmed");
        f.signIn("mona.khalil");
        Check.rejected(f.hospital.callNext(ahmed.id()), "own");
    }

    @Test
    public void disabledAccountCannotSignIn() {
        f.signIn("admin");
        String accountantId = f.hospital.users().get().stream().filter(u -> u.username().equals("accountant")).findFirst().orElseThrow().id();
        Check.ok(f.hospital.setUserActive(accountantId, false));
        f.hospital.logout();
        Check.that(f.hospital.login("accountant", "careflow1").isFailure(), "disabled account");
    }

    @Test
    public void administratorCannotDisableTheirOwnAccount() {
        f.signIn("admin");
        String adminId = f.hospital.users().get().stream().filter(u -> u.username().equals("admin")).findFirst().orElseThrow().id();
        Check.that(f.hospital.setUserActive(adminId, false).isFailure(), "self lock-out");
    }

    @Test
    public void passwordsAreNeverStoredInPlainText() {
        boolean leaked = f.storage.snapshot().values().stream().flatMap(java.util.List::stream).anyMatch(row -> row.contains("careflow1"));
        Check.that(!leaked, "plain-text password found in storage");
    }

    @Test
    public void newUserRulesAreEnforced() {
        f.signIn("admin");
        Check.that(f.hospital.createUser(new UserForm("admin", "Someone Else", Role.RECEPTIONIST, null, "abc12345")).isFailure(), "duplicate username");
        Check.that(f.hospital.createUser(new UserForm("new.user", "New User", Role.RECEPTIONIST, null, "short")).isFailure(), "weak password");
        Check.that(f.hospital.createUser(new UserForm("new.doctor", "New Doctor", Role.DOCTOR, null, "abc12345")).isFailure(), "doctor without profile");
        Check.ok(f.hospital.createUser(new UserForm("new.user", "New User", Role.RECEPTIONIST, null, "abc12345")));
        f.hospital.logout();
        Check.ok(f.hospital.login("new.user", "abc12345"));
    }

    @Test
    public void signOutEndsTheSession() {
        f.signIn("admin");
        Check.ok(f.hospital.dashboard());
        f.hospital.logout();
        Check.rejected(f.hospital.dashboard(), "sign in");
    }
}
