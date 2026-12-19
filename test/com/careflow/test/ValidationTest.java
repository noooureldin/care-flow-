package com.careflow.test;

import com.careflow.dto.PatientForm;
import com.careflow.dto.VitalsInput;
import com.careflow.validation.ValidationResult;
import com.careflow.validation.rules.AgeRange;
import com.careflow.validation.rules.BloodPressure;
import com.careflow.validation.rules.PasswordStrength;
import com.careflow.validation.rules.PersonName;
import com.careflow.validation.rules.PhoneNumber;
import com.careflow.validation.rules.Username;
import com.careflow.validation.validators.PatientValidator;
import com.careflow.validation.validators.VitalsValidator;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneOffset;

/** Normal, invalid and boundary input for the validation layer. */
public class ValidationTest {

    private final Clock clock = Clock.fixed(Fixture.START, ZoneOffset.UTC);
    private final LocalDate today = LocalDate.now(clock);

    private PatientForm patient(String name, String phone, LocalDate born) {
        return new PatientForm(name, phone, "12 Fouad Street", born, "Karim Mahmoud", "01098765432", "");
    }

    @Test
    public void validPatientIsAccepted() {
        ValidationResult result = new PatientValidator(clock).validate(patient("Sara Mahmoud", "01012345678", today.minusYears(30)));
        Check.that(result.isValid(), "unexpected: " + result.errors());
    }

    @Test
    public void ageRuleBoundaries() {
        AgeRange rule = new AgeRange(0, 130, clock);
        Check.that(rule.violation("Date of birth", today).isEmpty(), "born today is age 0 and allowed");
        Check.that(rule.violation("Date of birth", today.minusYears(130)).isEmpty(), "exactly 130 allowed");
        Check.that(rule.violation("Date of birth", today.minusYears(131)).isPresent(), "131 rejected");
        Check.that(rule.violation("Date of birth", today.plusDays(1)).isPresent(), "future date rejected");
    }

    @Test
    public void futureBirthDateIsRejectedWithOneMessage() {
        ValidationResult result = new PatientValidator(clock).validate(patient("Sara Mahmoud", "01012345678", today.plusDays(3)));
        Check.that(!result.isValid(), "must be invalid");
        Check.equal(1, result.errors().size());
    }

    @Test
    public void missingBirthDateIsReported() {
        ValidationResult result = new PatientValidator(clock).validate(patient("Sara Mahmoud", "01012345678", null));
        Check.that(result.errors().stream().anyMatch(e -> e.toLowerCase().contains("date of birth")), result.errors().toString());
    }

    @Test
    public void everyBadFieldIsReportedTogether() {
        ValidationResult result = new PatientValidator(clock).validate(patient("", "12", null));
        Check.that(result.errors().size() >= 3, "expected several messages, got " + result.errors());
    }

    @Test
    public void emergencyPhoneMustDifferFromPatientPhone() {
        PatientForm form = new PatientForm("Sara Mahmoud", "0101 234 5678", "12 Fouad Street", today.minusYears(30),
                "Karim Mahmoud", "01012345678", "");
        ValidationResult result = new PatientValidator(clock).validate(form);
        Check.that(result.errors().stream().anyMatch(e -> e.contains("different")), result.errors().toString());
    }

    @Test
    public void phoneBoundaries() {
        PhoneNumber rule = new PhoneNumber();
        Check.that(rule.violation("Phone", "12345678").isEmpty(), "8 digits is the minimum");
        Check.that(rule.violation("Phone", "1234567").isPresent(), "7 digits too short");
        Check.that(rule.violation("Phone", "+201012345678").isEmpty(), "leading plus allowed");
        Check.that(rule.violation("Phone", "123456789012345").isEmpty(), "15 digits is the maximum");
        Check.that(rule.violation("Phone", "1234567890123456").isPresent(), "16 digits too long");
        Check.that(rule.violation("Phone", "01a12345678").isPresent(), "letters rejected");
    }

    @Test
    public void personNameRejectsDigitsAndSymbols() {
        Check.that(new PersonName().violation("Name", "Sara Mahmoud").isEmpty(), "plain name accepted");
        Check.that(new PersonName().violation("Name", "Sara 123").isPresent(), "digits rejected");
        Check.that(new PersonName().violation("Name", "Sara <b>").isPresent(), "markup rejected");
    }

    @Test
    public void usernameAndPasswordRules() {
        Check.that(new Username().violation("Username", "ahmed.hassan").isEmpty(), "valid username");
        Check.that(new Username().violation("Username", "Ahmed Hassan").isPresent(), "capitals and spaces rejected");
        Check.that(new Username().violation("Username", "ab").isPresent(), "too short");
        Check.that(new PasswordStrength().violation("Password", "abc123").isEmpty(), "6 characters with letter and digit");
        Check.that(new PasswordStrength().violation("Password", "abc12").isPresent(), "5 characters rejected");
        Check.that(new PasswordStrength().violation("Password", "abcdefgh").isPresent(), "no digit rejected");
    }

    @Test
    public void bloodPressureFormat() {
        BloodPressure rule = new BloodPressure();
        Check.that(rule.violation("Blood pressure", "120/80").isEmpty(), "normal reading");
        Check.that(rule.violation("Blood pressure", "80/120").isPresent(), "diastolic above systolic rejected");
        Check.that(rule.violation("Blood pressure", "abc").isPresent(), "text rejected");
    }

    @Test
    public void vitalsBoundaries() {
        VitalsValidator validator = new VitalsValidator();
        Check.that(validator.validate(new VitalsInput("120/80", "72", "36.6", "98")).isValid(), "normal vitals");
        Check.that(validator.validate(VitalsInput.EMPTY).isValid(), "all vitals optional");
        Check.that(!validator.validate(new VitalsInput("", "-5", "", "")).isValid(), "negative heart rate rejected");
        Check.that(!validator.validate(new VitalsInput("", "", "", "101")).isValid(), "oxygen above 100 rejected");
        Check.that(!validator.validate(new VitalsInput("", "", "abc", "")).isValid(), "temperature must be numeric");
    }
}
