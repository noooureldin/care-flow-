package com.careflow.service;

import com.careflow.util.Messages;
import com.careflow.dto.MedicationForm;
import com.careflow.event.EventType;
import com.careflow.model.ActivityKind;
import com.careflow.model.Medication;
import com.careflow.repository.MedicationRepository;
import com.careflow.util.DisplayNames;
import com.careflow.util.Money;
import com.careflow.util.Result;
import com.careflow.validation.ValidationResult;
import com.careflow.validation.Validator;

import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/** The pharmacy catalogue and its stock levels. */
public final class InventoryService {

    private final MedicationRepository medications;
    private final Validator<MedicationForm> validator;
    private final Validator<Integer> quantityValidator;
    private final UnitOfWork work;
    private final ActivityLog log;

    public InventoryService(MedicationRepository medications, Validator<MedicationForm> validator,
                            Validator<Integer> quantityValidator, UnitOfWork work, ActivityLog log) {
        this.medications = medications;
        this.validator = validator;
        this.quantityValidator = quantityValidator;
        this.work = work;
        this.log = log;
    }

    public List<Medication> list(String query) {
        String text = query == null ? "" : query.trim().toLowerCase(Locale.ROOT);
        List<Medication> found = medications.find(m -> text.isEmpty()
                || m.name().toLowerCase(Locale.ROOT).contains(text)
                || m.category().toLowerCase(Locale.ROOT).contains(text));
        found.sort(Comparator.comparing(Medication::name));
        return found;
    }

    public Result<Medication> add(MedicationForm form) {
        ValidationResult check = validator.validate(form);
        if (!check.isValid()) {
            return check.toFailure();
        }
        return work.run(() -> {
            if (medications.findByName(form.name(), null).isPresent()) {
                return Result.fail(Messages.get("inventory-service.is-already-in-the-catalogue", DisplayNames.clean(form.name())));
            }
            Medication medication = new Medication(medications.nextId(), DisplayNames.clean(form.name()),
                    DisplayNames.clean(form.category()), form.stock(), form.reorderLevel(), Money.scale(form.unitPrice()));
            medications.save(medication);
            log.record(ActivityKind.PHARMACY, "Medication added: " + medication.name());
            return Result.ok(medication);
        }, EventType.PHARMACY);
    }

    public Result<Medication> update(String medicationId, MedicationForm form) {
        ValidationResult check = validator.validate(form);
        if (!check.isValid()) {
            return check.toFailure();
        }
        return work.run(() -> medications.require(medicationId, "medication").flatMap(existing -> {
            if (medications.findByName(form.name(), medicationId).isPresent()) {
                return Result.fail(Messages.get("inventory-service.another-medication-already-uses-the", DisplayNames.clean(form.name())));
            }
            Medication updated = new Medication(medicationId, DisplayNames.clean(form.name()),
                    DisplayNames.clean(form.category()), form.stock(), form.reorderLevel(), Money.scale(form.unitPrice()));
            medications.save(updated);
            log.record(ActivityKind.PHARMACY, "Medication updated: " + updated.name());
            return Result.ok(updated);
        }), EventType.PHARMACY);
    }

    public Result<Medication> addStock(String medicationId, Integer quantity) {
        ValidationResult check = quantityValidator.validate(quantity);
        if (!check.isValid()) {
            return check.toFailure();
        }
        return work.run(() -> medications.require(medicationId, "medication").flatMap(existing -> {
            long newStock = (long) existing.stock() + quantity;
            if (newStock > 1_000_000) {
                return Result.fail(Messages.get("inventory-service.stock-cannot-exceed-units"));
            }
            Medication updated = existing.withStock((int) newStock);
            medications.save(updated);
            log.record(ActivityKind.PHARMACY, "Stock added: " + quantity + " x " + updated.name());
            return Result.ok(updated);
        }), EventType.PHARMACY);
    }
}
